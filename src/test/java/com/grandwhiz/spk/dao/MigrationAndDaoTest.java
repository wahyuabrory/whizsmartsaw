package com.grandwhiz.spk.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.config.MigrationRunner;
import com.grandwhiz.spk.model.CalculationResult;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.CriterionType;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.util.DataAccessException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mindrot.jbcrypt.BCrypt;

class MigrationAndDaoTest {

    @TempDir
    Path tempDir;

    private Path dbPath;
    private DatabaseManager dbManager;
    private UserDao userDao;
    private CriterionDao criterionDao;
    private ServiceAlternativeDao alternativeDao;
    private EvaluationPeriodDao periodDao;
    private EvaluationScoreDao scoreDao;
    private CalculationResultDao resultDao;

    @BeforeEach
    void setUp() {
        dbPath = tempDir.resolve("spk_test.db");
        dbManager = new DatabaseManager(dbPath);
        MigrationRunner.migrate(dbManager);

        userDao = new UserDao(dbManager);
        criterionDao = new CriterionDao(dbManager);
        alternativeDao = new ServiceAlternativeDao(dbManager);
        periodDao = new EvaluationPeriodDao(dbManager);
        scoreDao = new EvaluationScoreDao(dbManager);
        resultDao = new CalculationResultDao(dbManager);
    }

    @Test
    void flywayMigrationSeedsMasterDataAndSingleFileJournalMode() throws Exception {
        List<Criterion> criteria = criterionDao.findAllActive();
        assertEquals(5, criteria.size());
        double weightSum = criteria.stream().mapToDouble(Criterion::getNormalizedWeight).sum();
        assertEquals(1.0, weightSum, 1e-6);
        assertEquals("C1", criteria.get(0).getCode());
        assertEquals(CriterionType.BENEFIT, criteria.get(0).getType());

        List<ServiceAlternative> alternatives = alternativeDao.findAllActive();
        assertEquals(6, alternatives.size());
        assertEquals("A1", alternatives.get(0).getCode());
        assertEquals("A6", alternatives.get(5).getCode());

        User admin = userDao.findByUsername("admin").orElseThrow();
        User manajer = userDao.findByUsername("manajer").orElseThrow();
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals(Role.MANAJER, manajer.getRole());
        assertTrue(BCrypt.checkpw("admin123", admin.getPasswordHash()));
        assertTrue(BCrypt.checkpw("manajer123", manajer.getPasswordHash()));
        assertFalse(BCrypt.checkpw("salah", admin.getPasswordHash()));

        try (Connection conn = dbManager.openConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA journal_mode")) {
            assertTrue(rs.next());
            assertEquals("delete", rs.getString(1).toLowerCase());
        }
        assertTrue(Files.exists(dbPath));
        assertFalse(Files.exists(tempDir.resolve("spk_test.db-wal")));
        assertFalse(Files.exists(tempDir.resolve("spk_test.db-shm")));

        // Idempotensi migrasi ulang
        MigrationRunner.migrate(dbManager);
        assertEquals(5, criterionDao.findAll().size());
        assertEquals(6, alternativeDao.findAll().size());
        assertEquals(2, userDao.findAll().size());
    }

    @Test
    void userDaoCrudAndUniqueConstraint() {
        assertEquals(1, userDao.countActiveAdmins());

        User qa2 = new User(0, "qa_staff", "QA Staff 2", Role.ADMIN, true);
        qa2.setPasswordHash(BCrypt.hashpw("pass123", BCrypt.gensalt()));
        User inserted = userDao.insert(qa2);
        assertTrue(inserted.getId() > 0);
        assertNotNull(inserted.getCreatedAt());
        assertEquals(2, userDao.countActiveAdmins());

        inserted.setFullName("QA Senior");
        inserted.setRole(Role.MANAJER);
        userDao.update(inserted);
        assertEquals(1, userDao.countActiveAdmins());
        assertEquals("QA Senior", userDao.findById(inserted.getId()).orElseThrow().getFullName());

        String newHash = BCrypt.hashpw("rahasiaBaru", BCrypt.gensalt());
        userDao.updatePasswordHash(inserted.getId(), newHash);
        assertTrue(BCrypt.checkpw("rahasiaBaru", userDao.findById(inserted.getId()).orElseThrow().getPasswordHash()));

        userDao.setActive(inserted.getId(), false);
        assertFalse(userDao.findById(inserted.getId()).orElseThrow().isActive());

        User duplicate = new User(0, "admin", "Duplicate", Role.MANAJER, true);
        duplicate.setPasswordHash("hash");
        assertThrows(DataAccessException.class, () -> userDao.insert(duplicate));
    }

    @Test
    void criterionAndAlternativeDaoCrudAndUsageDetection() {
        List<Criterion> criteria = criterionDao.findAllActive();
        double[] rawWeights = {30.0, 25.0, 20.0, 15.0, 10.0};
        for (int i = 0; i < criteria.size(); i++) {
            criteria.get(i).setRawWeight(rawWeights[i]);
            criteria.get(i).setNormalizedWeight(rawWeights[i] / 100.0);
        }

        dbManager.executeInTransaction(conn -> {
            criterionDao.updateWeightsBatch(conn, criteria);
            return null;
        });

        List<Criterion> updated = criterionDao.findAllActive();
        assertEquals(0.30, updated.get(0).getNormalizedWeight(), 1e-6);
        assertEquals(0.10, updated.get(4).getNormalizedWeight(), 1e-6);

        ServiceAlternative extra = alternativeDao.insert(
                new ServiceAlternative(0, "A7", "Pelayanan Valet & Parkir", "Layanan parkir tamu", true));
        assertEquals(7, alternativeDao.findAllActive().size());
        alternativeDao.setActive(extra.getId(), false);
        assertEquals(6, alternativeDao.findAllActive().size());
        assertEquals(7, alternativeDao.findAll().size());

        assertFalse(criterionDao.isUsedInScores(updated.get(0).getId()));
        assertFalse(alternativeDao.isUsedInEvaluations(alternativeDao.findAllActive().get(0).getId()));

        EvaluationPeriod period = periodDao.insert(new EvaluationPeriod(
                0, "2026-Q4", "Triwulan IV 2026", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), true, null));
        scoreDao.upsertBatch(period.getId(), List.of(
                new EvaluationScore(0, period.getId(), alternativeDao.findAllActive().get(0).getId(), updated.get(0).getId(), 4.25, 30)));

        assertTrue(criterionDao.isUsedInScores(updated.get(0).getId()));
        assertTrue(alternativeDao.isUsedInEvaluations(alternativeDao.findAllActive().get(0).getId()));
    }

    @Test
    void periodScoresResultsAtomicTransactionAndSqliteConstraints() {
        EvaluationPeriod p1 = periodDao.insert(new EvaluationPeriod(
                0, "2026-Q3", "Triwulan III 2026", LocalDate.of(2026, 7, 1), LocalDate.of(2026, 9, 30), true, null));
        EvaluationPeriod p2 = periodDao.insert(new EvaluationPeriod(
                0, "2026-Q4", "Triwulan IV 2026", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), false, null));

        periodDao.setActivePeriod(p2.getId());
        assertEquals(p2.getId(), periodDao.findActive().orElseThrow().getId());
        assertFalse(periodDao.findById(p1.getId()).orElseThrow().isActive());

        List<ServiceAlternative> alts = alternativeDao.findAllActive();
        List<Criterion> crits = criterionDao.findAllActive();

        List<EvaluationScore> matrix = new ArrayList<>();
        for (int i = 0; i < alts.size(); i++) {
            for (int j = 0; j < crits.size(); j++) {
                matrix.add(new EvaluationScore(0, p2.getId(), alts.get(i).getId(), crits.get(j).getId(), 4.00, 25));
            }
        }
        scoreDao.upsertBatch(p2.getId(), matrix);
        assertEquals(30, scoreDao.findByPeriodId(p2.getId()).size());

        // Upsert nilai baru pada sel pertama tidak boleh menduplikasi baris
        scoreDao.upsertBatch(p2.getId(), List.of(
                new EvaluationScore(0, p2.getId(), alts.get(0).getId(), crits.get(0).getId(), 4.80, 32)));
        assertEquals(30, scoreDao.findByPeriodId(p2.getId()).size());
        assertEquals(4.80, scoreDao.findByPeriodId(p2.getId()).get(0).getScoreValue(), 1e-6);

        // Simpan hasil perhitungan dalam transaksi dan urutkan berdasar rank
        List<CalculationResult> calcResults = List.of(
                new CalculationResult(0, p2.getId(), alts.get(1).getId(), 0.7810, 2, "Performa Baik", "C3", 3.50, "{}"),
                new CalculationResult(0, p2.getId(), alts.get(0).getId(), 0.9450, 1, "Layanan Unggulan", "C5", 4.10, "{}")
        );
        dbManager.executeInTransaction(conn -> {
            resultDao.replaceForPeriod(conn, p2.getId(), calcResults);
            periodDao.updateCalculatedAt(conn, p2.getId(), Instant.now());
            return null;
        });

        List<CalculationResult> storedResults = resultDao.findByPeriodIdOrderedByRank(p2.getId());
        assertEquals(2, storedResults.size());
        assertEquals(1, storedResults.get(0).getRankPosition());
        assertEquals(alts.get(0).getId(), storedResults.get(0).getAlternativeId());
        assertNotNull(periodDao.findById(p2.getId()).orElseThrow().getCalculatedAt());

        // CHECK constraint: rentang skor harus 1.00 - 5.00
        assertThrows(DataAccessException.class, () -> scoreDao.upsertBatch(p2.getId(), List.of(
                new EvaluationScore(0, p2.getId(), alts.get(0).getId(), crits.get(0).getId(), 0.50, 10))));
        assertThrows(DataAccessException.class, () -> scoreDao.upsertBatch(p2.getId(), List.of(
                new EvaluationScore(0, p2.getId(), alts.get(0).getId(), crits.get(0).getId(), 5.50, 10))));

        // FOREIGN KEY constraint: period_id tidak ada harus ditolak
        assertThrows(DataAccessException.class, () -> scoreDao.upsertBatch(99999L, List.of(
                new EvaluationScore(0, 99999L, alts.get(0).getId(), crits.get(0).getId(), 4.00, 10))));

        // Rollback atomik: kegagalan di akhir transaksi membatalkan perubahan awal transaksi
        assertThrows(IllegalStateException.class, () -> dbManager.executeInTransaction(conn -> {
            scoreDao.deleteByPeriodId(conn, p2.getId());
            throw new IllegalStateException("Simulasi gagal di tengah transaksi");
        }));
        assertEquals(30, scoreDao.findByPeriodId(p2.getId()).size());
    }
}

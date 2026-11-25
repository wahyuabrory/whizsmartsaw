package com.grandwhiz.spk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.config.MigrationRunner;
import com.grandwhiz.spk.dao.CalculationResultDao;
import com.grandwhiz.spk.dao.CriterionDao;
import com.grandwhiz.spk.dao.EvaluationPeriodDao;
import com.grandwhiz.spk.dao.EvaluationScoreDao;
import com.grandwhiz.spk.dao.ServiceAlternativeDao;
import com.grandwhiz.spk.dao.UserDao;
import com.grandwhiz.spk.model.Criterion;
import com.grandwhiz.spk.model.EvaluationPeriod;
import com.grandwhiz.spk.model.EvaluationScore;
import com.grandwhiz.spk.model.Role;
import com.grandwhiz.spk.model.ServiceAlternative;
import com.grandwhiz.spk.model.SmartSawCalculationOutput;
import com.grandwhiz.spk.model.User;
import com.grandwhiz.spk.util.AppEventBus;
import com.grandwhiz.spk.util.NumberFormatUtil;
import com.grandwhiz.spk.util.SessionContext;
import com.grandwhiz.spk.util.ValidationException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BusinessServicesIntegrationTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private UserService userService;
    private MasterDataService masterDataService;
    private EvaluationService evaluationService;

    @BeforeEach
    void setUp() {
        SessionContext.clear();
        AppEventBus.clearAll();

        DatabaseManager dbManager = new DatabaseManager(tempDir.resolve("spk_services_test.db"));
        MigrationRunner.migrate(dbManager);

        UserDao userDao = new UserDao(dbManager);
        CriterionDao criterionDao = new CriterionDao(dbManager);
        ServiceAlternativeDao alternativeDao = new ServiceAlternativeDao(dbManager);
        EvaluationPeriodDao periodDao = new EvaluationPeriodDao(dbManager);
        EvaluationScoreDao scoreDao = new EvaluationScoreDao(dbManager);
        CalculationResultDao resultDao = new CalculationResultDao(dbManager);
        SmartSawCalculatorService calculatorService = new SmartSawCalculatorService();

        authService = new AuthService(userDao);
        userService = new UserService(userDao);
        masterDataService = new MasterDataService(dbManager, criterionDao, alternativeDao, calculatorService);
        evaluationService = new EvaluationService(
                dbManager, periodDao, scoreDao, resultDao, criterionDao, alternativeDao, calculatorService);
    }

    @AfterEach
    void tearDown() {
        SessionContext.clear();
        AppEventBus.clearAll();
    }

    @Test
    void authServiceValidatesCredentialsAndActiveStatus() {
        User admin = authService.login("admin", "admin123");
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals(admin.getId(), SessionContext.getCurrentUser().getId());

        assertThrows(ValidationException.class, () -> authService.login("admin", "wrongpass"));
        assertThrows(ValidationException.class, () -> authService.login("unknown", "admin123"));

        User disabledUser = userService.createUser("nonaktif", "Akun Nonaktif", "rahasia123", Role.MANAJER);
        userService.setUserActive(disabledUser.getId(), false);

        authService.logout();
        assertThrows(ValidationException.class, () -> authService.login("nonaktif", "rahasia123"));
    }

    @Test
    void rbacRejectsWriteOperationsWhenLoggedInAsManajer() {
        authService.login("manajer", "manajer123");

        assertThrows(ValidationException.class, () -> userService.listAllUsers());
        assertThrows(ValidationException.class, () ->
                userService.createUser("baru", "User Baru", "pass123", Role.MANAJER));
        assertThrows(ValidationException.class, () ->
                masterDataService.createAlternative("A7", "Valet", ""));
        assertThrows(ValidationException.class, () ->
                evaluationService.createPeriod("2026-Q4", "Q4", LocalDate.now(), LocalDate.now().plusDays(10), true));

        // MANAJER tetap boleh mengubah password miliknya sendiri
        userService.changeOwnPassword("manajer123", "manajerBaru99");
        authService.logout();
        User relogin = authService.login("manajer", "manajerBaru99");
        assertEquals(Role.MANAJER, relogin.getRole());
    }

    @Test
    void userServiceProtectsSelfAndLastActiveAdmin() {
        User admin = authService.login("admin", "admin123");

        assertThrows(ValidationException.class, () -> userService.setUserActive(admin.getId(), false));
        assertThrows(ValidationException.class, () ->
                userService.updateUser(admin.getId(), admin.getFullName(), Role.MANAJER, true));

        User admin2 = userService.createUser("qa2", "Staf QA 2", "secret123", Role.ADMIN);
        userService.setUserActive(admin2.getId(), false);
        assertEquals(1, userService.listAllUsers().stream()
                .filter(u -> u.getRole() == Role.ADMIN && u.isActive()).count());
    }

    @Test
    void masterDataAndEvaluationServicePreserveHistoricalSnapshot() {
        authService.login("admin", "admin123");

        // 1. Update bobot SMART menjadi [25, 30, 20, 15, 10]
        List<Criterion> criteria = masterDataService.listActiveCriteria();
        double[] weights = {25.0, 30.0, 20.0, 15.0, 10.0};
        for (int i = 0; i < criteria.size(); i++) {
            criteria.get(i).setRawWeight(weights[i]);
        }
        List<Criterion> updatedCriteria = masterDataService.updateCriteriaWeightsAndTypes(criteria);
        assertEquals("0.2500", NumberFormatUtil.formatDecimal4(updatedCriteria.get(0).getNormalizedWeight()));
        assertEquals("0.1000", NumberFormatUtil.formatDecimal4(updatedCriteria.get(4).getNormalizedWeight()));

        // 2. Buat periode aktif dan isi matriks 6 x 5
        EvaluationPeriod period = evaluationService.createPeriod(
                "2026-Q4", "Evaluasi Triwulan IV 2026",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), true);
        assertNotNull(SessionContext.getActivePeriod());

        List<ServiceAlternative> alternatives = masterDataService.listActiveAlternatives();
        double[][] matrix = {
                {4.50, 4.40, 4.60, 4.50, 4.20},
                {4.80, 4.70, 4.40, 4.60, 4.50},
                {4.20, 4.10, 4.00, 4.30, 4.10},
                {3.80, 3.50, 3.20, 3.90, 3.60},
                {4.00, 3.90, 3.80, 4.00, 3.90},
                {4.40, 4.30, 4.20, 4.40, 4.30}
        };
        List<EvaluationScore> scores = new ArrayList<>();
        for (int i = 0; i < alternatives.size(); i++) {
            for (int j = 0; j < updatedCriteria.size(); j++) {
                scores.add(new EvaluationScore(
                        0, period.getId(), alternatives.get(i).getId(), updatedCriteria.get(j).getId(), matrix[i][j], 40));
            }
        }
        evaluationService.saveScores(period.getId(), scores);

        SmartSawCalculationOutput liveOutput = evaluationService.calculateAndSave(period.getId());
        assertEquals("A2", liveOutput.getRankedAlternatives().get(0).getAlternative().getCode());
        assertEquals("A4", liveOutput.getRankedAlternatives().get(5).getAlternative().getCode());
        assertNotNull(evaluationService.getActivePeriod().orElseThrow().getCalculatedAt());

        // 3. Ubah bobot master & nonaktifkan salah satu alternatif setelah perhitungan
        for (Criterion c : updatedCriteria) {
            c.setRawWeight(10.0);
        }
        masterDataService.updateCriteriaWeightsAndTypes(updatedCriteria);
        masterDataService.setAlternativeActive(alternatives.get(5).getId(), false);

        // 4. Hasil periode historis tetap merekonstruksi bobot [0.25, 0.30, 0.20, 0.15, 0.10] & 6 layanan persis!
        SmartSawCalculationOutput historical = evaluationService.loadSavedCalculationOutput(period.getId()).orElseThrow();
        assertEquals(6, historical.getRankedAlternatives().size());
        assertEquals("0.2500", NumberFormatUtil.formatDecimal4(historical.getSmartWeights().get(0).getNormalizedWeight()));
        assertEquals("0.9913", NumberFormatUtil.formatDecimal4(historical.getRankedAlternatives().get(0).getPreferenceScore()));
        assertTrue(historical.getRankedAlternatives().get(5).getStatusLabel().equals("Prioritas Utama Perbaikan"));
    }
}

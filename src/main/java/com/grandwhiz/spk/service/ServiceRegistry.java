package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.DatabaseManager;
import com.grandwhiz.spk.dao.CalculationResultDao;
import com.grandwhiz.spk.dao.CriterionDao;
import com.grandwhiz.spk.dao.EvaluationPeriodDao;
import com.grandwhiz.spk.dao.EvaluationScoreDao;
import com.grandwhiz.spk.dao.ServiceAlternativeDao;
import com.grandwhiz.spk.dao.UserDao;
import java.util.Objects;

/**
 * Container singleton sederhana untuk menghubungkan Service Layer dengan UI Layer.
 */
public final class ServiceRegistry {

    private static ServiceRegistry instance;

    private final DatabaseManager databaseManager;
    private final SmartSawCalculatorService calculatorService;
    private final AuthService authService;
    private final UserService userService;
    private final MasterDataService masterDataService;
    private final EvaluationService evaluationService;
    private final CsvImportService csvImportService;
    private final PdfReportService pdfReportService;
    private final BackupService backupService;

    private ServiceRegistry(DatabaseManager databaseManager) {
        this.databaseManager = Objects.requireNonNull(databaseManager, "DatabaseManager tidak boleh null");
        UserDao userDao = new UserDao(databaseManager);
        CriterionDao criterionDao = new CriterionDao(databaseManager);
        ServiceAlternativeDao alternativeDao = new ServiceAlternativeDao(databaseManager);
        EvaluationPeriodDao periodDao = new EvaluationPeriodDao(databaseManager);
        EvaluationScoreDao scoreDao = new EvaluationScoreDao(databaseManager);
        CalculationResultDao resultDao = new CalculationResultDao(databaseManager);

        this.calculatorService = new SmartSawCalculatorService();
        this.authService = new AuthService(userDao);
        this.userService = new UserService(userDao);
        this.masterDataService = new MasterDataService(
                databaseManager, criterionDao, alternativeDao, calculatorService);
        this.evaluationService = new EvaluationService(
                databaseManager, periodDao, scoreDao, resultDao, criterionDao, alternativeDao, calculatorService);
        this.csvImportService = new CsvImportService();
        this.pdfReportService = new PdfReportService();
        this.backupService = new BackupService(databaseManager);
    }

    public static synchronized void initialize(DatabaseManager databaseManager) {
        instance = new ServiceRegistry(databaseManager);
    }

    public static synchronized ServiceRegistry get() {
        if (instance == null) {
            throw new IllegalStateException("ServiceRegistry belum diinisialisasi saat startup.");
        }
        return instance;
    }

    public static synchronized boolean isInitialized() {
        return instance != null;
    }

    public DatabaseManager databaseManager() {
        return databaseManager;
    }

    public SmartSawCalculatorService calculatorService() {
        return calculatorService;
    }

    public AuthService authService() {
        return authService;
    }

    public UserService userService() {
        return userService;
    }

    public MasterDataService masterDataService() {
        return masterDataService;
    }

    public EvaluationService evaluationService() {
        return evaluationService;
    }

    public CsvImportService csvImportService() {
        return csvImportService;
    }

    public PdfReportService pdfReportService() {
        return pdfReportService;
    }

    public BackupService backupService() {
        return backupService;
    }
}

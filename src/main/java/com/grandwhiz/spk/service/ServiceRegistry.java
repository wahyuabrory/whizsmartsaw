package com.grandwhiz.spk.service;

import com.grandwhiz.spk.config.AppConfig;
import com.grandwhiz.spk.repository.CalculationRepository;
import com.grandwhiz.spk.repository.DatabaseConfig;
import com.grandwhiz.spk.repository.MasterDataRepository;
import com.grandwhiz.spk.repository.PeriodRepository;
import com.grandwhiz.spk.repository.SurveyRepository;
import com.grandwhiz.spk.repository.UserRepository;

/**
 * Container singleton sederhana penyedia seluruh service, repository, dan konfigurasi aplikasi.
 */
public final class ServiceRegistry {

    private static ServiceRegistry instance;

    private final AppConfig appConfig;
    private final DatabaseConfig databaseConfig;
    private final AuthService authService;
    private final UserService userService;
    private final MasterDataService masterDataService;
    private final ImportParserService importParserService;
    private final EvaluationService evaluationService;
    private final PdfReportService pdfReportService;

    private ServiceRegistry(AppConfig appConfig, DatabaseConfig databaseConfig) {
        this.appConfig = appConfig;
        this.databaseConfig = databaseConfig;

        UserRepository userRepo = new UserRepository(databaseConfig);
        MasterDataRepository masterRepo = new MasterDataRepository(databaseConfig);
        PeriodRepository periodRepo = new PeriodRepository(databaseConfig);
        SurveyRepository surveyRepo = new SurveyRepository(databaseConfig);
        CalculationRepository calcRepo = new CalculationRepository(databaseConfig);

        SmartSawCalculator calculator = new SmartSawCalculator();
        this.authService = new AuthService(userRepo);
        this.userService = new UserService(userRepo);
        this.masterDataService = new MasterDataService(masterRepo);
        this.importParserService = new ImportParserService();
        this.evaluationService = new EvaluationService(periodRepo, masterRepo, surveyRepo, calcRepo, calculator);
        this.pdfReportService = new PdfReportService();
    }

    public static synchronized void initialize(AppConfig appConfig, DatabaseConfig databaseConfig) {
        instance = new ServiceRegistry(appConfig, databaseConfig);
    }

    public static synchronized ServiceRegistry getInstance() {
        if (instance == null) {
            throw new IllegalStateException("ServiceRegistry belum diinisialisasi.");
        }
        return instance;
    }

    public AppConfig getAppConfig() {
        return appConfig;
    }

    public DatabaseConfig getDatabaseConfig() {
        return databaseConfig;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public UserService getUserService() {
        return userService;
    }

    public MasterDataService getMasterDataService() {
        return masterDataService;
    }

    public ImportParserService getImportParserService() {
        return importParserService;
    }

    public EvaluationService getEvaluationService() {
        return evaluationService;
    }

    public PdfReportService getPdfReportService() {
        return pdfReportService;
    }
}

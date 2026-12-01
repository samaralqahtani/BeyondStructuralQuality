public class ProjectMainLayout extends SomeBaseLayout {

    private final ProjectInformationService projectInformationService;
    private final ProjectSideNavigationComponent projectSideNavigationComponent;
    private final DataManagerMenu dataManagerMenu;

    @Autowired
    public ProjectMainLayout(
            AuthenticationContext authenticationContext,
            UserInformationService userInformationService,
            ProjectInformationService projectInformationService,
            ExperimentInformationService experimentInformationService,
            AddExperimentToProjectService addExperimentToProjectService,
            UserPermissions userPermissions,
            SpeciesLookupService speciesLookupService,
            FooterComponentFactory footerComponentFactory,
            TerminologyService terminologyService,
            MessageSourceNotificationFactory messageSourceNotificationFactory,
            AnnouncementService announcementService) {

        super(validateNotNull(footerComponentFactory, "footerComponentFactory"), 
              validateNotNull(announcementService, "announcementService"));

        this.projectInformationService = validateNotNull(projectInformationService, "projectInformationService");
        this.projectSideNavigationComponent = createProjectSideNavigationComponent(
                projectInformationService,
                experimentInformationService,
                addExperimentToProjectService,
                userPermissions,
                speciesLookupService,
                terminologyService,
                messageSourceNotificationFactory
        );

        this.dataManagerMenu = createDataManagerMenu(authenticationContext);

        setupLayout();
    }

    private static <T> T validateNotNull(T object, String name) {
        return requireNonNull(object, name + " must not be null");
    }

    private ProjectSideNavigationComponent createProjectSideNavigationComponent(
            ProjectInformationService projectInformationService,
            ExperimentInformationService experimentInformationService,
            AddExperimentToProjectService addExperimentToProjectService,
            UserPermissions userPermissions,
            SpeciesLookupService speciesLookupService,
            TerminologyService terminologyService,
            MessageSourceNotificationFactory messageSourceNotificationFactory) {

        return new ProjectSideNavigationComponent(
                projectInformationService,
                experimentInformationService,
                addExperimentToProjectService,
                userPermissions,
                speciesLookupService,
                terminologyService,
                validateNotNull(messageSourceNotificationFactory, "messageSourceNotificationFactory")
        );
    }

    private DataManagerMenu createDataManagerMenu(AuthenticationContext authenticationContext) {
        return new DataManagerMenu(validateNotNull(authenticationContext, "authenticationContext"));
    }

    private void setupLayout() {
        Span projectMainNavbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
        projectMainNavbar.addClassName("project-main-layout-navbar");
        addToNavbar(projectMainNavbar);
        addClassName("project-main-layout");
    }
}
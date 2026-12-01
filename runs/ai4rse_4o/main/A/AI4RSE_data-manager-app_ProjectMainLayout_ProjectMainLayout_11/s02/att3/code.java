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
        this.projectSideNavigationComponent = initializeSideNavigationComponent(
                projectInformationService,
                experimentInformationService,
                addExperimentToProjectService,
                userPermissions,
                speciesLookupService,
                terminologyService,
                messageSourceNotificationFactory
        );

        this.dataManagerMenu = initializeDataManagerMenu(authenticationContext);

        configureLayout();
    }

    private static <T> T validateNotNull(T object, String message) {
        return requireNonNull(object, message + " must not be null");
    }

    private ProjectSideNavigationComponent initializeSideNavigationComponent(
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
                messageSourceNotificationFactory
        );
    }

    private DataManagerMenu initializeDataManagerMenu(AuthenticationContext authenticationContext) {
        return new DataManagerMenu(validateNotNull(authenticationContext, "authenticationContext"));
    }

    private void configureLayout() {
        addToNavbar(createNavbar());
        addClassName("project-main-layout");
    }

    private Span createNavbar() {
        Span navbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
        navbar.addClassName("project-main-layout-navbar");
        return navbar;
    }
}
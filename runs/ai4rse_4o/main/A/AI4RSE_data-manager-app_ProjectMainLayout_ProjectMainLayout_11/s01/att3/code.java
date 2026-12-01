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

        super(validateDependency(footerComponentFactory, "FooterComponentFactory"),
              validateDependency(announcementService, "AnnouncementService"));

        validateDependencies(
                authenticationContext, userInformationService, projectInformationService,
                experimentInformationService, addExperimentToProjectService, speciesLookupService,
                messageSourceNotificationFactory);

        this.projectInformationService = projectInformationService;
        this.projectSideNavigationComponent = createProjectSideNavigationComponent(
                projectInformationService, experimentInformationService, addExperimentToProjectService,
                userPermissions, speciesLookupService, terminologyService, messageSourceNotificationFactory);

        this.dataManagerMenu = new DataManagerMenu(authenticationContext);

        setupLayout();
    }

    private static <T> T validateDependency(T dependency, String dependencyName) {
        return requireNonNull(dependency, dependencyName + " must not be null");
    }

    private void validateDependencies(Object... dependencies) {
        for (Object dependency : dependencies) {
            requireNonNull(dependency, dependency.getClass().getSimpleName() + " must not be null");
        }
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
                messageSourceNotificationFactory);
    }

    private void setupLayout() {
        addToNavbar(createNavbar());
        addClassName("project-main-layout");
    }

    private Span createNavbar() {
        Span navbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
        navbar.addClassName("project-main-layout-navbar");
        return navbar;
    }
}
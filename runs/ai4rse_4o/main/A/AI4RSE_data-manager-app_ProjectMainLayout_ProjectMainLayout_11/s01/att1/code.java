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

        super(requireNonNull(footerComponentFactory), requireNonNull(announcementService));
        validateDependencies(authenticationContext, userInformationService, projectInformationService,
                experimentInformationService, addExperimentToProjectService, speciesLookupService,
                messageSourceNotificationFactory);

        this.projectInformationService = projectInformationService;
        this.projectSideNavigationComponent = createProjectSideNavigationComponent(
                projectInformationService, experimentInformationService, addExperimentToProjectService,
                userPermissions, speciesLookupService, terminologyService, messageSourceNotificationFactory);

        this.dataManagerMenu = new DataManagerMenu(authenticationContext);

        setupLayout();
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
        Span projectMainNavbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
        projectMainNavbar.addClassName("project-main-layout-navbar");
        addToNavbar(projectMainNavbar);
        addClassName("project-main-layout");
    }
}
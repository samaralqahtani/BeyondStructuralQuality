public ProjectMainLayout(
    @Autowired AuthenticationContext authenticationContext,
    @Autowired UserInformationService userInformationService,
    @Autowired ProjectInformationService projectInformationService,
    @Autowired ExperimentInformationService experimentInformationService,
    @Autowired AddExperimentToProjectService addExperimentToProjectService,
    @Autowired UserPermissions userPermissions,
    @Autowired SpeciesLookupService speciesLookupService,
    @Autowired FooterComponentFactory footerComponentFactory,
    @Autowired TerminologyService terminologyService,
    @Autowired MessageSourceNotificationFactory messageSourceNotificationFactory,
    @Autowired AnnouncementService announcementService) {

    super(requireNonNull(footerComponentFactory), requireNonNull(announcementService));
    validateDependencies(authenticationContext, userInformationService, projectInformationService,
        experimentInformationService, addExperimentToProjectService, speciesLookupService,
        messageSourceNotificationFactory);

    this.projectInformationService = projectInformationService;
    this.projectSideNavigationComponent = createProjectSideNavigationComponent(
        projectInformationService, experimentInformationService, addExperimentToProjectService,
        userPermissions, speciesLookupService, terminologyService, messageSourceNotificationFactory);

    this.dataManagerMenu = new DataManagerMenu(authenticationContext);

    initializeLayout();
}

private void validateDependencies(
    AuthenticationContext authenticationContext,
    UserInformationService userInformationService,
    ProjectInformationService projectInformationService,
    ExperimentInformationService experimentInformationService,
    AddExperimentToProjectService addExperimentToProjectService,
    SpeciesLookupService speciesLookupService,
    MessageSourceNotificationFactory messageSourceNotificationFactory) {

    requireNonNull(authenticationContext, "AuthenticationContext must not be null");
    requireNonNull(userInformationService, "UserInformationService must not be null");
    requireNonNull(projectInformationService, "ProjectInformationService must not be null");
    requireNonNull(experimentInformationService, "ExperimentInformationService must not be null");
    requireNonNull(addExperimentToProjectService, "AddExperimentToProjectService must not be null");
    requireNonNull(speciesLookupService, "SpeciesLookupService must not be null");
    requireNonNull(messageSourceNotificationFactory, "MessageSourceNotificationFactory must not be null");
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

private void initializeLayout() {
    Span projectMainNavbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
    projectMainNavbar.addClassName("project-main-layout-navbar");
    addToNavbar(projectMainNavbar);
    addClassName("project-main-layout");
}
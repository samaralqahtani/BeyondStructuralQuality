public ProjectMainLayout(@Autowired AuthenticationContext authenticationContext,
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
    super(requireNonNull(footerComponentFactory), announcementService);
    validateDependencies(authenticationContext, userInformationService, projectInformationService, 
        experimentInformationService, addExperimentToProjectService, speciesLookupService, 
        messageSourceNotificationFactory);
    
    this.projectInformationService = projectInformationService;
    this.projectSideNavigationComponent = createProjectSideNavigationComponent(
        projectInformationService, experimentInformationService, addExperimentToProjectService,
        userPermissions, speciesLookupService, terminologyService, messageSourceNotificationFactory);
    
    initializeLayout();
}

private void validateDependencies(AuthenticationContext authenticationContext,
                                UserInformationService userInformationService,
                                ProjectInformationService projectInformationService,
                                ExperimentInformationService experimentInformationService,
                                AddExperimentToProjectService addExperimentToProjectService,
                                SpeciesLookupService speciesLookupService,
                                MessageSourceNotificationFactory messageSourceNotificationFactory) {
    requireNonNull(authenticationContext);
    requireNonNull(userInformationService);
    requireNonNull(projectInformationService);
    requireNonNull(experimentInformationService);
    requireNonNull(addExperimentToProjectService);
    requireNonNull(speciesLookupService);
    requireNonNull(messageSourceNotificationFactory, "messageSourceNotificationFactory must not be null");
}

private ProjectSideNavigationComponent createProjectSideNavigationComponent(
        ProjectInformationService projectInfoService,
        ExperimentInformationService experimentInfoService,
        AddExperimentToProjectService addExperimentService,
        UserPermissions userPermissions,
        SpeciesLookupService speciesLookupService,
        TerminologyService terminologyService,
        MessageSourceNotificationFactory notificationFactory) {
    return new ProjectSideNavigationComponent(projectInfoService, experimentInfoService, 
        addExperimentService, userPermissions, speciesLookupService, terminologyService, 
        notificationFactory);
}

private void initializeLayout() {
    dataManagerMenu = new DataManagerMenu(authenticationContext);
    Span projectMainNavbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
    projectMainNavbar.addClassName("project-main-layout-navbar");
    addToNavbar(projectMainNavbar);
    addClassName("project-main-layout");
}
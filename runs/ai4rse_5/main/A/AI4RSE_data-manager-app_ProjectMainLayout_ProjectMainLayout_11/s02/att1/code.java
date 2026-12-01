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

  this.projectInformationService = requireNonNull(projectInformationService);
  this.projectSideNavigationComponent = createProjectSideNavigation(
      experimentInformationService,
      addExperimentToProjectService,
      userPermissions,
      speciesLookupService,
      terminologyService,
      messageSourceNotificationFactory);

  this.dataManagerMenu = new DataManagerMenu(requireNonNull(authenticationContext));

  addToNavbar(createNavbar());
  addClassName("project-main-layout");

  requireNonNull(userInformationService);
}

private ProjectSideNavigationComponent createProjectSideNavigation(
    ExperimentInformationService experimentInformationService,
    AddExperimentToProjectService addExperimentToProjectService,
    UserPermissions userPermissions,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService,
    MessageSourceNotificationFactory messageSourceNotificationFactory) {

  return new ProjectSideNavigationComponent(
      projectInformationService,
      requireNonNull(experimentInformationService),
      requireNonNull(addExperimentToProjectService),
      requireNonNull(userPermissions),
      requireNonNull(speciesLookupService),
      requireNonNull(terminologyService),
      requireNonNull(
          messageSourceNotificationFactory,
          "messageSourceNotificationFactory must not be null"));
}

private Span createNavbar() {
  Span navbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
  navbar.addClassName("project-main-layout-navbar");
  return navbar;
}
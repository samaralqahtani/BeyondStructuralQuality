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
    MessageSourceNotificationFactory notificationFactory,
    AnnouncementService announcementService) {

  super(requireNonNull(footerComponentFactory), requireNonNull(announcementService));

  requireNonNull(userInformationService);
  this.projectInformationService = requireNonNull(projectInformationService);
  this.projectSideNavigationComponent = new ProjectSideNavigationComponent(
      this.projectInformationService,
      requireNonNull(experimentInformationService),
      requireNonNull(addExperimentToProjectService),
      requireNonNull(userPermissions),
      requireNonNull(speciesLookupService),
      requireNonNull(terminologyService),
      requireNonNull(notificationFactory, "notificationFactory must not be null"));

  this.dataManagerMenu = new DataManagerMenu(requireNonNull(authenticationContext));

  configureNavbar();
  addClassName("project-main-layout");
}

private void configureNavbar() {
  var navbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
  navbar.addClassName("project-main-layout-navbar");
  addToNavbar(navbar);
}
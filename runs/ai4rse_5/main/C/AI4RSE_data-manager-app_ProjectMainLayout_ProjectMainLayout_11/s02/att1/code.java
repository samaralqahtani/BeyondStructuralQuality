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

  super(requireNonNull(footerComponentFactory), announcementService);

  requireNonNull(userInformationService);
  this.projectInformationService = requireNonNull(projectInformationService);

  projectSideNavigationComponent = new ProjectSideNavigationComponent(
      this.projectInformationService,
      requireNonNull(experimentInformationService),
      requireNonNull(addExperimentToProjectService),
      requireNonNull(userPermissions),
      requireNonNull(speciesLookupService),
      requireNonNull(terminologyService),
      requireNonNull(
          messageSourceNotificationFactory,
          "messageSourceNotificationFactory must not be null"));

  dataManagerMenu = new DataManagerMenu(requireNonNull(authenticationContext));

  initializeNavbar();
  addClassName("project-main-layout");
}

private void initializeNavbar() {
  Span navbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
  navbar.addClassName("project-main-layout-navbar");
  addToNavbar(navbar);
}
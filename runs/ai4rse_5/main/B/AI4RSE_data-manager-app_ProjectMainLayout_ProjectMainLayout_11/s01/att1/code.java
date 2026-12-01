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
  super(
      requireNonNull(footerComponentFactory, "footerComponentFactory must not be null"),
      requireNonNull(announcementService, "announcementService must not be null"));

  requireNonNull(userInformationService, "userInformationService must not be null");
  this.projectInformationService =
      requireNonNull(projectInformationService, "projectInformationService must not be null");
  this.projectSideNavigationComponent = createProjectSideNavigation(
      this.projectInformationService,
      experimentInformationService,
      addExperimentToProjectService,
      userPermissions,
      speciesLookupService,
      terminologyService,
      messageSourceNotificationFactory);
  this.dataManagerMenu = new DataManagerMenu(
      requireNonNull(authenticationContext, "authenticationContext must not be null"));

  addToNavbar(createProjectNavbar());
  addClassName("project-main-layout");
}

private ProjectSideNavigationComponent createProjectSideNavigation(
    ProjectInformationService projectInformationService,
    ExperimentInformationService experimentInformationService,
    AddExperimentToProjectService addExperimentToProjectService,
    UserPermissions userPermissions,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService,
    MessageSourceNotificationFactory notificationFactory) {
  return new ProjectSideNavigationComponent(
      projectInformationService,
      requireNonNull(experimentInformationService,
          "experimentInformationService must not be null"),
      requireNonNull(addExperimentToProjectService,
          "addExperimentToProjectService must not be null"),
      requireNonNull(userPermissions, "userPermissions must not be null"),
      requireNonNull(speciesLookupService, "speciesLookupService must not be null"),
      requireNonNull(terminologyService, "terminologyService must not be null"),
      requireNonNull(notificationFactory,
          "messageSourceNotificationFactory must not be null"));
}

private Span createProjectNavbar() {
  Span navbar = new Span(createDrawerToggleAndTitleBar(), dataManagerMenu);
  navbar.addClassName("project-main-layout-navbar");
  return navbar;
}
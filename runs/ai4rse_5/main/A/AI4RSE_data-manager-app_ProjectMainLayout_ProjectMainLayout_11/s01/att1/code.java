@Autowired
public ProjectMainLayout(
    ProjectInformationService projectInformationService,
    ProjectSideNavigationComponent projectSideNavigationComponent,
    DataManagerMenu dataManagerMenu,
    FooterComponentFactory footerComponentFactory,
    AnnouncementService announcementService) {
  super(requireNonNull(footerComponentFactory), requireNonNull(announcementService));

  this.projectInformationService = requireNonNull(projectInformationService);
  this.projectSideNavigationComponent = requireNonNull(projectSideNavigationComponent);
  this.dataManagerMenu = requireNonNull(dataManagerMenu);

  configureLayout();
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
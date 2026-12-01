private void buildDesignSection(ProjectOverview projectOverview, Project project) {
  projectDesignSection.setHeader(createProjectDesignHeader(project));
  projectDesignSection.setContent(createProjectDesignContent(projectOverview, project));
}

private SectionHeader createProjectDesignHeader(Project project) {
  return new SectionHeader(
      new SectionTitle("Project Design"),
      new ActionBar(createProjectDesignEditButton(project)));
}

private Button createProjectDesignEditButton(Project project) {
  var editButton = new Button("Edit");
  editButton.addClickListener(event -> openProjectDesignDialog(project));
  return editButton;
}

private void openProjectDesignDialog(Project project) {
  var form = new ProjectDesignForm();
  form.setContent(convertToInfo(project));

  var dialog = createEditDesignDialog(form, form);
  dialog.registerCancelAction(dialog::close);
  dialog.registerConfirmAction(
      () -> updateProjectDesign(dialog, project, form));
  dialog.open();
  add(dialog);
}

private void updateProjectDesign(
    AppDialog dialog, Project project, ProjectDesignForm form) {
  dialog.close();
  submitRequest(
      new ProjectUpdateRequest(
          project.getId().value(),
          form.getProjectDesign()));
}

private SectionContent createProjectDesignContent(
    ProjectOverview projectOverview, Project project) {
  var content = new SectionContent();
  content.add(createProjectIdentifierHeading());
  content.add(createProjectIdentifier(projectOverview));
  content.add(createObjectiveDetails(project));
  return content;
}

private Heading createProjectIdentifierHeading() {
  return Heading.withIconAndText(
      VaadinIcon.NOTEBOOK.create(),
      "Project ID and Title");
}

private SimpleParagraph createProjectIdentifier(ProjectOverview projectOverview) {
  return new SimpleParagraph(
      "%s - %s".formatted(
          projectOverview.projectCode(),
          projectOverview.projectTitle()));
}

private CollapsibleDetails createObjectiveDetails(Project project) {
  var details = new Details();
  details.setSummary(
      Heading.withIconAndText(
          VaadinIcon.MODAL_LIST.create(),
          "Objective"));
  details.add(
      new SimpleParagraph(
          project.getProjectIntent().objective().objective()));

  var collapsibleDetails = new CollapsibleDetails(details);
  collapsibleDetails.collapse();
  collapsibleDetails.addClassNames(
      "background-color-grey",
      "padding-left-05",
      "padding-right-05",
      "line-height-01",
      "max-width-55rem",
      "text-justify",
      "border",
      "border-color-none",
      "rounded-03");
  return collapsibleDetails;
}
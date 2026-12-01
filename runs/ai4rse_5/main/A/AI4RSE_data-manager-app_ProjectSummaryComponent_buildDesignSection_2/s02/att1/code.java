private void buildDesignSection(ProjectOverview projectInformation, Project project) {
  projectDesignSection.setHeader(createDesignSectionHeader(project));
  projectDesignSection.setContent(createDesignSectionContent(projectInformation, project));
}

private SectionHeader createDesignSectionHeader(Project project) {
  return new SectionHeader(
      new SectionTitle("Project Design"),
      new ActionBar(createEditDesignButton(project)));
}

private Button createEditDesignButton(Project project) {
  var editButton = new Button("Edit");
  editButton.addClickListener(event -> openDesignDialog(project));
  return editButton;
}

private void openDesignDialog(Project project) {
  var form = new ProjectDesignForm();
  form.setContent(convertToInfo(project));

  var dialog = createEditDesignDialog(form, form);
  dialog.registerCancelAction(dialog::close);
  dialog.registerConfirmAction(() -> updateProjectDesign(project, form, dialog));

  add(dialog);
  dialog.open();
}

private void updateProjectDesign(
    Project project,
    ProjectDesignForm form,
    AppDialog dialog) {
  dialog.close();
  submitRequest(
      new ProjectUpdateRequest(
          project.getId().value(),
          form.getProjectDesign()));
}

private SectionContent createDesignSectionContent(
    ProjectOverview projectInformation,
    Project project) {
  var content = new SectionContent();
  content.add(Heading.withIconAndText(
      VaadinIcon.NOTEBOOK.create(),
      "Project ID and Title"));
  content.add(new SimpleParagraph(formatProjectIdentity(projectInformation)));
  content.add(createObjectiveDetails(project));
  return content;
}

private String formatProjectIdentity(ProjectOverview projectInformation) {
  return "%s - %s".formatted(
      projectInformation.projectCode(),
      projectInformation.projectTitle());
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
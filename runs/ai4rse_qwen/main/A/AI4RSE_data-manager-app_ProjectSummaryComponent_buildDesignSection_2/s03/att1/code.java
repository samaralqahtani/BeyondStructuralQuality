private void buildDesignSection(ProjectOverview projectInformation, Project project) {
    Button editButton = createEditButton(project);
    setupProjectDesignHeader(editButton);
    setupProjectDesignContent(projectInformation, project);
}

private Button createEditButton(Project project) {
    var editButton = new Button("Edit");
    editButton.addClickListener(listener -> openEditDialog(project));
    return editButton;
}

private void openEditDialog(Project project) {
    var form = new ProjectDesignForm();
    form.setContent(convertToInfo(project));
    AppDialog dialog = createEditDesignDialog(form, form);
    setupDialogActions(dialog, form, project);
    dialog.open();
    add(dialog);
}

private void setupDialogActions(AppDialog dialog, ProjectDesignForm form, Project project) {
    dialog.registerCancelAction(dialog::close);
    dialog.registerConfirmAction(() -> {
        dialog.close();
        submitRequest(new ProjectUpdateRequest(project.getId().value(), form.getProjectDesign()));
    });
}

private void setupProjectDesignHeader(Button editButton) {
    projectDesignSection.setHeader(
        new SectionHeader(new SectionTitle("Project Design"), new ActionBar(editButton)));
}

private void setupProjectDesignContent(ProjectOverview projectInformation, Project project) {
    var content = new SectionContent();
    content.add(createProjectIdAndTitleHeading());
    content.add(createProjectIdAndTitleParagraph(projectInformation));
    content.add(createCollapsibleObjectiveDetails(project));
    projectDesignSection.setContent(content);
}

private Heading createProjectIdAndTitleHeading() {
    return Heading.withIconAndText(VaadinIcon.NOTEBOOK.create(), "Project ID and Title");
}

private SimpleParagraph createProjectIdAndTitleParagraph(ProjectOverview projectInformation) {
    return new SimpleParagraph("%s - %s".formatted(projectInformation.projectCode(),
        projectInformation.projectTitle()));
}

private CollapsibleDetails createCollapsibleObjectiveDetails(Project project) {
    var details = new Details();
    details.removeAll();
    var objectiveTitle = Heading.withIconAndText(VaadinIcon.MODAL_LIST.create(), "Objective");
    var objective = new SimpleParagraph(project.getProjectIntent().objective().objective());
    details.setSummary(objectiveTitle);
    details.add(objective);
    var collapsibleDetails = new CollapsibleDetails(details);
    collapsibleDetails.collapse();
    collapsibleDetails.addClassNames("background-color-grey", "padding-left-05", "padding-right-05",
        "line-height-01", "max-width-55rem", "text-justify", "border", "border-color-none",
        "rounded-03");
    return collapsibleDetails;
}
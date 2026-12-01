private void buildDesignSection(ProjectOverview projectInformation, Project project) {
    Button editButton = createEditButton(project);
    
    projectDesignSection.setHeader(
        new SectionHeader(new SectionTitle("Project Design"), new ActionBar(editButton)));
    
    SectionContent content = new SectionContent();
    content.add(createProjectIdAndTitleSection(projectInformation));
    content.add(createObjectiveSection(project));
    
    projectDesignSection.setContent(content);
}

private Button createEditButton(Project project) {
    Button editButton = new Button("Edit");
    editButton.addClickListener(listener -> openEditDesignDialog(project));
    return editButton;
}

private Component createProjectIdAndTitleSection(ProjectOverview projectInformation) {
    Div container = new Div();
    container.add(Heading.withIconAndText(VaadinIcon.NOTEBOOK.create(), "Project ID and Title"));
    container.add(new SimpleParagraph("%s - %s".formatted(projectInformation.projectCode(),
        projectInformation.projectTitle())));
    return container;
}

private Component createObjectiveSection(Project project) {
    Details details = new Details();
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

private void openEditDesignDialog(Project project) {
    var form = new ProjectDesignForm();
    form.setContent(convertToInfo(project));
    
    AppDialog dialog = createEditDesignDialog(form, form);
    dialog.registerCancelAction(dialog::close);
    dialog.registerConfirmAction(() -> {
        dialog.close();
        submitRequest(
            new ProjectUpdateRequest(project.getId().value(), form.getProjectDesign()));
    });
    
    dialog.open();
    add(dialog);
}
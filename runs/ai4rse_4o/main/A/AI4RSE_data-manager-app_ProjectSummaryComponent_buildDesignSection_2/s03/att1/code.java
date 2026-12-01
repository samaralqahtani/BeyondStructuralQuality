private void buildDesignSection(ProjectOverview projectInformation, Project project) {
    Button editButton = createEditButton(project);
    projectDesignSection.setHeader(createSectionHeader(editButton));
    projectDesignSection.setContent(createSectionContent(projectInformation, project));
}

private Button createEditButton(Project project) {
    Button editButton = new Button("Edit");
    editButton.addClickListener(listener -> {
        ProjectDesignForm form = new ProjectDesignForm();
        form.setContent(convertToInfo(project));
        AppDialog dialog = createEditDesignDialog(form, form);
        configureDialogActions(dialog, form, project);
        dialog.open();
        add(dialog);
    });
    return editButton;
}

private void configureDialogActions(AppDialog dialog, ProjectDesignForm form, Project project) {
    dialog.registerCancelAction(dialog::close);
    dialog.registerConfirmAction(() -> {
        dialog.close();
        submitRequest(new ProjectUpdateRequest(project.getId().value(), form.getProjectDesign()));
    });
}

private SectionHeader createSectionHeader(Button editButton) {
    return new SectionHeader(
        new SectionTitle("Project Design"),
        new ActionBar(editButton)
    );
}

private SectionContent createSectionContent(ProjectOverview projectInformation, Project project) {
    SectionContent content = new SectionContent();
    content.add(createProjectIdAndTitle(projectInformation));
    content.add(createObjectiveDetails(project));
    return content;
}

private Component createProjectIdAndTitle(ProjectOverview projectInformation) {
    return Heading.withIconAndText(VaadinIcon.NOTEBOOK.create(), "Project ID and Title")
        .add(new SimpleParagraph("%s - %s".formatted(
            projectInformation.projectCode(),
            projectInformation.projectTitle()
        )));
}

private Component createObjectiveDetails(Project project) {
    Details details = new Details();
    details.removeAll();
    details.setSummary(Heading.withIconAndText(VaadinIcon.MODAL_LIST.create(), "Objective"));
    details.add(new SimpleParagraph(project.getProjectIntent().objective().objective()));

    CollapsibleDetails collapsibleDetails = new CollapsibleDetails(details);
    collapsibleDetails.collapse();
    collapsibleDetails.addClassNames(
        "background-color-grey", "padding-left-05", "padding-right-05",
        "line-height-01", "max-width-55rem", "text-justify", "border",
        "border-color-none", "rounded-03"
    );

    return collapsibleDetails;
}
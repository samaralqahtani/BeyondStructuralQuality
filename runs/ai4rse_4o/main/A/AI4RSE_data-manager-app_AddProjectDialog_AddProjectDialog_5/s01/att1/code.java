public AddProjectDialog(ProjectInformationService projectInformationService,
                        FinanceService financeService,
                        PersonLookupService personLookupService,
                        SpeciesLookupService speciesLookupService,
                        TerminologyService terminologyService) {
    super();
    validateDependencies(projectInformationService, financeService, personLookupService, speciesLookupService);

    initializeLayouts(projectInformationService, financeService, personLookupService, speciesLookupService, terminologyService);
    initializeDialog();
    initializeStepper();
    initializeButtons();
    configureFooter();
    setEscAction(it -> onCancelClicked());
}

private void validateDependencies(ProjectInformationService projectInformationService,
                                  FinanceService financeService,
                                  PersonLookupService personLookupService,
                                  SpeciesLookupService speciesLookupService) {
    requireNonNull(projectInformationService, "project information service must not be null");
    requireNonNull(financeService, "financeService must not be null");
    requireNonNull(personLookupService, "personLookupService must not be null");
    requireNonNull(speciesLookupService, "speciesLookupService must not be null");
}

private void initializeLayouts(ProjectInformationService projectInformationService,
                               FinanceService financeService,
                               PersonLookupService personLookupService,
                               SpeciesLookupService speciesLookupService,
                               TerminologyService terminologyService) {
    this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
    this.fundingInformationLayout = new FundingInformationLayout();
    this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
    this.experimentalInformationLayout = new ExperimentalInformationLayout(speciesLookupService, terminologyService);
    this.stepContent = new HashMap<>();
}

private void initializeDialog() {
    addClassName("add-project-dialog");
    setHeaderTitle("Create Project");
    dialogContent = new Div();
    dialogContent.addClassName("layout-container");
    add(generateSectionDivider(), dialogContent, generateSectionDivider());
}

private void initializeStepper() {
    stepper = new Stepper(this::createArrowSpan);
    add(generateSectionDivider(), stepper, generateSectionDivider());

    StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
    addStep(stepper, "Funding Information", fundingInformationLayout);
    addStep(stepper, "Project Collaborators", collaboratorsLayout);
    addStep(stepper, "Experimental Information", experimentalInformationLayout);
    stepper.setSelectedStep(projectDesign);

    stepper.addStepSelectionListener(event -> {
        setDialogContent(event.getSelectedStep());
        adaptFooterButtons(event.getSelectedStep());
    });

    setDialogContent(stepper.getFirstStep());
}

private void initializeButtons() {
    nextButton = createButton("Next", "primary", "next", this::onNextClicked);
    confirmButton = createButton("Confirm", "primary", "confirm", this::onConfirmClicked);
    backButton = createButton("Back", "back", this::onBackClicked);
}

private Button createButton(String text, String... classNames) {
    Button button = new Button(text);
    button.addClassNames(classNames);
    return button;
}

private Button createButton(String text, String className, ComponentEventListener<ClickEvent<Button>> clickListener) {
    Button button = createButton(text, className);
    button.addClickListener(clickListener);
    return button;
}

private void configureFooter() {
    Button cancelButton = createButton("Cancel", "cancel", clickEvent -> onCancelClicked());
    DialogFooter footer = getFooter();
    Div rightButtons = new Div();
    rightButtons.addClassName("footer-right-buttons-container");
    rightButtons.add(cancelButton, nextButton, confirmButton);
    footer.add(backButton, rightButtons);
    adaptFooterButtons(stepper.getFirstStep());
}
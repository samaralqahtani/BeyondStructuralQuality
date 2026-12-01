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
    initializeFooter();
}

private void validateDependencies(ProjectInformationService projectInformationService,
                                  FinanceService financeService,
                                  PersonLookupService personLookupService,
                                  SpeciesLookupService speciesLookupService) {
    requireNonNull(projectInformationService, "project information service must not be null");
    requireNonNull(financeService, "financeService must not be null");
    requireNonNull(personLookupService, "personLookupService must not be null");
    requireNonNull(speciesLookupService, "ontologyTermInformationService must not be null");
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
    setDialogContent(stepper.getFirstStep());

    stepper.addStepSelectionListener(event -> {
        setDialogContent(event.getSelectedStep());
        adaptFooterButtons(event.getSelectedStep());
    });
}

private void initializeFooter() {
    nextButton = createFooterButton("Next", "primary", "next", this::onNextClicked);
    confirmButton = createFooterButton("Confirm", "primary", "confirm", this::onConfirmClicked);
    backButton = createFooterButton("Back", "back", this::onBackClicked);
    Button cancelButton = createFooterButton("Cancel", "cancel", clickEvent -> onCancelClicked());

    DialogFooter footer = getFooter();
    Div rightButtons = new Div();
    rightButtons.addClassName("footer-right-buttons-container");
    rightButtons.add(cancelButton, nextButton, confirmButton);
    footer.add(backButton, rightButtons);

    adaptFooterButtons(stepper.getFirstStep());
    setEscAction(it -> onCancelClicked());
}

private Button createFooterButton(String text, String... classNames) {
    Button button = new Button(text);
    button.addClassNames(classNames);
    return button;
}

private Button createFooterButton(String text, String className, ComponentEventListener<ClickEvent<Button>> listener) {
    Button button = createFooterButton(text, className);
    button.addClickListener(listener);
    return button;
}
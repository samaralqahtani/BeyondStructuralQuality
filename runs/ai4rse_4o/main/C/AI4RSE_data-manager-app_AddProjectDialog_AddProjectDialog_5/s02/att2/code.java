public AddProjectDialog(ProjectInformationService projectInformationService,
                        FinanceService financeService,
                        PersonLookupService personLookupService,
                        SpeciesLookupService speciesLookupService,
                        TerminologyService terminologyService) {
    super();

    validateDependencies(projectInformationService, financeService, personLookupService, speciesLookupService);

    this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
    this.fundingInformationLayout = new FundingInformationLayout();
    this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
    this.experimentalInformationLayout = new ExperimentalInformationLayout(speciesLookupService, terminologyService);
    this.stepContent = initializeStepContent();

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

private Map<String, Component> initializeStepContent() {
    return new HashMap<>();
}

private void initializeDialog() {
    addClassName("add-project-dialog");
    setHeaderTitle("Create Project");

    this.dialogContent = createDialogContent();
    add(generateSectionDivider(), dialogContent, generateSectionDivider());
}

private Div createDialogContent() {
    Div content = new Div();
    content.addClassName("layout-container");
    return content;
}

private void initializeStepper() {
    this.stepper = createStepper();
    add(generateSectionDivider(), stepper, generateSectionDivider());

    StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
    addStep(stepper, "Funding Information", fundingInformationLayout);
    addStep(stepper, "Project Collaborators", collaboratorsLayout);
    addStep(stepper, "Experimental Information", experimentalInformationLayout);

    stepper.setSelectedStep(projectDesign);
    setDialogContent(stepper.getFirstStep());

    stepper.addStepSelectionListener(event -> handleStepSelection(event.getSelectedStep()));
}

private Stepper createStepper() {
    return new Stepper(this::createArrowSpan);
}

private void handleStepSelection(StepIndicator selectedStep) {
    setDialogContent(selectedStep);
    adaptFooterButtons(selectedStep);
}

private void initializeFooter() {
    this.nextButton = createFooterButton("Next", "primary", "next", this::onNextClicked);
    this.confirmButton = createFooterButton("Confirm", "primary", "confirm", this::onConfirmClicked);
    this.backButton = createFooterButton("Back", "back", this::onBackClicked);
    Button cancelButton = createFooterButton("Cancel", "cancel", clickEvent -> onCancelClicked());

    DialogFooter footer = getFooter();
    Div rightButtons = createFooterRightButtons(cancelButton);
    footer.add(backButton, rightButtons);

    adaptFooterButtons(stepper.getFirstStep());
    setEscAction(it -> onCancelClicked());
}

private Div createFooterRightButtons(Button cancelButton) {
    Div rightButtons = new Div();
    rightButtons.addClassName("footer-right-buttons-container");
    rightButtons.add(cancelButton, nextButton, confirmButton);
    return rightButtons;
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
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
    this.stepContent = new HashMap<>();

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

private void initializeDialog() {
    addClassName("add-project-dialog");
    setHeaderTitle("Create Project");

    Div content = new Div();
    content.addClassName("layout-container");
    this.dialogContent = content;

    add(generateSectionDivider(), dialogContent, generateSectionDivider());
}

private void initializeStepper() {
    Stepper stepperComponent = new Stepper(this::createArrowSpan);
    this.stepper = stepperComponent;

    add(generateSectionDivider(), stepper, generateSectionDivider());

    StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
    addStep(stepper, "Funding Information", fundingInformationLayout);
    addStep(stepper, "Project Collaborators", collaboratorsLayout);
    addStep(stepper, "Experimental Information", experimentalInformationLayout);

    stepper.setSelectedStep(projectDesign);
    setDialogContent(stepper.getFirstStep());

    stepper.addStepSelectionListener(event -> handleStepSelection(event.getSelectedStep()));
}

private void handleStepSelection(StepIndicator selectedStep) {
    setDialogContent(selectedStep);
    adaptFooterButtons(selectedStep);
}

private void initializeFooter() {
    Button next = createFooterButton("Next", "primary", "next", this::onNextClicked);
    this.nextButton = next;

    Button confirm = createFooterButton("Confirm", "primary", "confirm", this::onConfirmClicked);
    this.confirmButton = confirm;

    Button back = createFooterButton("Back", "back", this::onBackClicked);
    this.backButton = back;

    Button cancel = createFooterButton("Cancel", "cancel", clickEvent -> onCancelClicked());

    DialogFooter footer = getFooter();
    Div rightButtons = createFooterRightButtons(cancel);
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

private Button createFooterButton(String text, String className, ComponentEventListener<ClickEvent<Button>> listener) {
    Button button = new Button(text);
    button.addClassName(className);
    button.addClickListener(listener);
    return button;
}

private static Span generateSectionDivider() {
    return new Span(new Hr());
}
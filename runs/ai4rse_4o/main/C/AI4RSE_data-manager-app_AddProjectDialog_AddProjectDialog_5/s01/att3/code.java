public AddProjectDialog(ProjectInformationService projectInformationService,
                        FinanceService financeService,
                        PersonLookupService personLookupService,
                        SpeciesLookupService speciesLookupService,
                        TerminologyService terminologyService) {
    super();

    validateDependencies(projectInformationService, financeService, personLookupService, speciesLookupService);

    this.projectDesignLayout = createProjectDesignLayout(projectInformationService, financeService);
    this.fundingInformationLayout = new FundingInformationLayout();
    this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
    this.experimentalInformationLayout = createExperimentalInformationLayout(speciesLookupService, terminologyService);
    this.stepContent = initializeStepContent();

    initializeDialogProperties();
    this.stepper = initializeStepper();
    initializeFooterButtons();
    setEscAction(it -> onCancelClicked());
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

private ProjectDesignLayout createProjectDesignLayout(ProjectInformationService projectInformationService,
                                                      FinanceService financeService) {
    return new ProjectDesignLayout(projectInformationService, financeService);
}

private ExperimentalInformationLayout createExperimentalInformationLayout(SpeciesLookupService speciesLookupService,
                                                                          TerminologyService terminologyService) {
    return new ExperimentalInformationLayout(speciesLookupService, terminologyService);
}

private Map<String, Component> initializeStepContent() {
    return new HashMap<>();
}

private void initializeDialogProperties() {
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

private Stepper initializeStepper() {
    Stepper stepper = new Stepper(this::createArrowSpan);
    StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
    addStep(stepper, "Funding Information", fundingInformationLayout);
    addStep(stepper, "Project Collaborators", collaboratorsLayout);
    addStep(stepper, "Experimental Information", experimentalInformationLayout);
    stepper.setSelectedStep(projectDesign);
    setDialogContent(projectDesign);

    stepper.addStepSelectionListener(event -> handleStepSelection(event.getSelectedStep()));
    return stepper;
}

private void handleStepSelection(StepIndicator selectedStep) {
    setDialogContent(selectedStep);
    adaptFooterButtons(selectedStep);
}

private void initializeFooterButtons() {
    this.nextButton = createFooterButton("Next", "primary", "next", this::onNextClicked);
    this.confirmButton = createFooterButton("Confirm", "primary", "confirm", this::onConfirmClicked);
    this.backButton = createFooterButton("Back", "back", this::onBackClicked);
    Button cancelButton = createFooterButton("Cancel", "cancel", clickEvent -> onCancelClicked());

    DialogFooter footer = getFooter();
    Div rightButtons = createFooterRightButtons(cancelButton);
    footer.add(backButton, rightButtons);

    adaptFooterButtons(stepper.getFirstStep());
}

private Div createFooterRightButtons(Button cancelButton) {
    Div rightButtons = new Div();
    rightButtons.addClassName("footer-right-buttons-container");
    rightButtons.add(cancelButton, nextButton, confirmButton);
    return rightButtons;
}

private Button createFooterButton(String text, String className, ComponentEventListener<ClickEvent<Button>> clickListener) {
    Button button = new Button(text);
    button.addClassName(className);
    button.addClickListener(clickListener);
    return button;
}
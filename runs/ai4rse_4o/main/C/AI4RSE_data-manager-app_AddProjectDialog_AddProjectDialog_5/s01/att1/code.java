public AddProjectDialog(ProjectInformationService projectInformationService,
                        FinanceService financeService,
                        PersonLookupService personLookupService,
                        SpeciesLookupService speciesLookupService,
                        TerminologyService terminologyService) {
    super();

    validateDependencies(projectInformationService, financeService, personLookupService, speciesLookupService);

    initializeLayouts(projectInformationService, financeService, personLookupService, speciesLookupService, terminologyService);
    initializeDialogProperties();
    initializeStepper();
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

private void initializeDialogProperties() {
    addClassName("add-project-dialog");
    setHeaderTitle("Create Project");
    this.dialogContent = new Div();
    this.dialogContent.addClassName("layout-container");
    add(generateSectionDivider(), createStepper(), generateSectionDivider(), dialogContent, generateSectionDivider());
}

private Stepper createStepper() {
    this.stepper = new Stepper(this::createArrowSpan);
    StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
    addStep(stepper, "Funding Information", fundingInformationLayout);
    addStep(stepper, "Project Collaborators", collaboratorsLayout);
    addStep(stepper, "Experimental Information", experimentalInformationLayout);
    stepper.setSelectedStep(projectDesign);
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
    Div rightButtons = new Div();
    rightButtons.addClassName("footer-right-buttons-container");
    rightButtons.add(cancelButton, nextButton, confirmButton);
    footer.add(backButton, rightButtons);

    adaptFooterButtons(stepper.getFirstStep());
}

private Button createFooterButton(String text, String className, ComponentEventListener<ClickEvent<Button>> clickListener) {
    Button button = new Button(text);
    button.addClassName(className);
    button.addClickListener(clickListener);
    return button;
}

private Button createFooterButton(String text, String... classNames) {
    Button button = new Button(text);
    button.addClassNames(classNames);
    return button;
}
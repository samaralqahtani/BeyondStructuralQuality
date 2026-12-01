public AddProjectDialog(ProjectInformationService projectInformationService,
      FinanceService financeService,
      PersonLookupService personLookupService,
      SpeciesLookupService speciesLookupService, TerminologyService terminologyService) {
    super();
    initializeDialog(projectInformationService, financeService, personLookupService, 
                   speciesLookupService, terminologyService);
}

private void initializeDialog(ProjectInformationService projectInformationService,
      FinanceService financeService,
      PersonLookupService personLookupService,
      SpeciesLookupService speciesLookupService, TerminologyService terminologyService) {
    
    addClassName("add-project-dialog");
    validateInputs(projectInformationService, financeService, personLookupService, speciesLookupService);
    
    initializeLayouts(projectInformationService, financeService, personLookupService, 
                     speciesLookupService, terminologyService);
    initializeStepContent();
    setupUI();
    setupFooter();
    setupEventListeners();
    setEscAction(it -> onCancelClicked());
}

private void validateInputs(ProjectInformationService projectInformationService,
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
      SpeciesLookupService speciesLookupService, TerminologyService terminologyService) {
    this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
    this.fundingInformationLayout = new FundingInformationLayout();
    this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
    this.experimentalInformationLayout = new ExperimentalInformationLayout(
        speciesLookupService, terminologyService);
}

private void initializeStepContent() {
    stepContent = new HashMap<>();
    setHeaderTitle("Create Project");
    dialogContent = new Div();
    dialogContent.addClassName("layout-container");

    stepper = new Stepper(this::createArrowSpan);
    add(generateSectionDivider(),
        stepper,
        generateSectionDivider(),
        dialogContent,
        generateSectionDivider());

    StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
    addStep(stepper, "Funding Information", fundingInformationLayout);
    addStep(stepper, "Project Collaborators", collaboratorsLayout);
    addStep(stepper, "Experimental Information", experimentalInformationLayout);
    stepper.setSelectedStep(projectDesign);
}

private void setupUI() {
    nextButton = new Button("Next");
    nextButton.addClassNames("primary", "next");
    
    confirmButton = new Button("Confirm");
    confirmButton.addClassNames("primary", "confirm");
    
    backButton = new Button("Back");
    backButton.addClassName("back");
    
    setDialogContent(stepper.getFirstStep());
    adaptFooterButtons(stepper.getFirstStep());
}

private void setupFooter() {
    Button cancelButton = new Button("Cancel");
    cancelButton.addClassName("cancel");
    cancelButton.addClickListener(clickEvent -> onCancelClicked());
    
    backButton.addClickListener(this::onBackClicked);
    nextButton.addClickListener(this::onNextClicked);
    confirmButton.addClickListener(this::onConfirmClicked);

    DialogFooter footer = getFooter();
    Div rightButtons = new Div();
    rightButtons.addClassName("footer-right-buttons-container");
    rightButtons.add(cancelButton, nextButton, confirmButton);
    footer.add(backButton, rightButtons);
}

private void setupEventListeners() {
    stepper.addStepSelectionListener(
        stepSelectedEvent -> {
          setDialogContent(stepSelectedEvent.getSelectedStep());
          adaptFooterButtons(stepSelectedEvent.getSelectedStep());
        });
}
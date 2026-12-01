public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService, TerminologyService terminologyService) {
  super();
  
  // Validate inputs
  requireNonNull(projectInformationService, "project information service must not be null");
  requireNonNull(financeService, "financeService must not be null");
  requireNonNull(personLookupService, "personLookupService must not be null");
  requireNonNull(speciesLookupService, "ontologyTermInformationService must not be null");
  
  // Initialize components
  this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  this.fundingInformationLayout = new FundingInformationLayout();
  this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  this.experimentalInformationLayout = new ExperimentalInformationLayout(speciesLookupService, terminologyService);
  
  // Setup dialog
  setupDialogBasics();
  setupDialogContent();
  setupStepper();
  setupNavigationButtons();
  setupFooter();
}

private void setupDialogBasics() {
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");
  
  // Initialize step content map
  stepContent = new HashMap<>();
  
  // Create stepper
  stepper = new Stepper(this::createArrowSpan);
  
  // Create dialog content container
  dialogContent = new Div();
  dialogContent.addClassName("layout-container");
  
  // Add components to dialog
  add(generateSectionDivider(),
      stepper,
      generateSectionDivider(),
      dialogContent,
      generateSectionDivider());
}

private void setupDialogContent() {
  // Add steps to stepper
  StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);
  stepper.setSelectedStep(projectDesign);
  
  // Set initial dialog content
  setDialogContent(stepper.getFirstStep());
}

private void setupStepper() {
  stepper.addStepSelectionListener(
      stepSelectedEvent -> {
        setDialogContent(stepSelectedEvent.getSelectedStep());
        adaptFooterButtons(stepSelectedEvent.getSelectedStep());
      });
}

private void setupNavigationButtons() {
  // Next button
  nextButton = new Button("Next");
  nextButton.addClassNames("primary", "next");
  nextButton.addClickListener(this::onNextClicked);

  // Confirm button
  confirmButton = new Button("Confirm");
  confirmButton.addClassNames("primary", "confirm");
  confirmButton.addClickListener(this::onConfirmClicked);

  // Back button
  backButton = new Button("Back");
  backButton.addClassName("back");
  backButton.addClickListener(this::onBackClicked);
  
  // Enable ESC key action
  setEscAction(it -> onCancelClicked());
}

private void setupFooter() {
  // Cancel button
  Button cancelButton = new Button("Cancel");
  cancelButton.addClassName("cancel");
  cancelButton.addClickListener(clickEvent -> onCancelClicked());

  // Configure footer layout
  DialogFooter footer = getFooter();
  Div rightButtons = new Div();
  rightButtons.addClassName("footer-right-buttons-container");
  rightButtons.add(cancelButton, nextButton, confirmButton);
  footer.add(backButton, rightButtons);
  
  // Adapt button visibility for first step
  adaptFooterButtons(stepper.getFirstStep());
}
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

  // Initialize layouts
  this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  this.fundingInformationLayout = new FundingInformationLayout();
  this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  this.experimentalInformationLayout = new ExperimentalInformationLayout(speciesLookupService, terminologyService);

  // Initialize instance fields
  this.stepContent = new HashMap<>();
  this.stepper = new Stepper(this::createArrowSpan);
  this.dialogContent = new Div();
  this.nextButton = new Button("Next");
  this.confirmButton = new Button("Confirm");
  this.backButton = new Button("Back");

  // Setup dialog basics
  setupDialogBasics();
  
  // Setup content and stepper
  setupDialogContent();
  setupStepper();
  
  // Setup navigation buttons
  setupNavigationButtons();
  setupFooter();
}

private void setupDialogBasics() {
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");

  dialogContent.addClassName("layout-container");

  add(generateSectionDivider(),
      stepper,
      generateSectionDivider(),
      dialogContent,
      generateSectionDivider());
}

private void setupDialogContent() {
  StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);
  stepper.setSelectedStep(projectDesign);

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
  nextButton.addClassNames("primary", "next");
  nextButton.addClickListener(this::onNextClicked);

  confirmButton.addClassNames("primary", "confirm");
  confirmButton.addClickListener(this::onConfirmClicked);

  backButton.addClassName("back");
  backButton.addClickListener(this::onBackClicked);

  setEscAction(it -> onCancelClicked());
}

private void setupFooter() {
  Button cancelButton = new Button("Cancel");
  cancelButton.addClassName("cancel");
  cancelButton.addClickListener(clickEvent -> onCancelClicked());

  DialogFooter footer = getFooter();
  Div rightButtons = new Div();
  rightButtons.addClassName("footer-right-buttons-container");
  rightButtons.add(cancelButton, nextButton, confirmButton);
  footer.add(backButton, rightButtons);
  
  adaptFooterButtons(stepper.getFirstStep());
}
public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService, 
    TerminologyService terminologyService) {
  super();
  
  // Validate inputs first
  validateInputs(projectInformationService, financeService, personLookupService, speciesLookupService);
  
  // Initialize layouts
  this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  this.fundingInformationLayout = new FundingInformationLayout();
  this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  this.experimentalInformationLayout = new ExperimentalInformationLayout(
      speciesLookupService, terminologyService);
  this.stepContent = new HashMap<>();
  
  // Setup dialog appearance
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");
  
  // Initialize UI components
  this.dialogContent = new Div();
  dialogContent.addClassName("layout-container");
  
  this.stepper = new Stepper(this::createArrowSpan);
  
  this.nextButton = new Button("Next");
  nextButton.addClassNames("primary", "next");
  
  this.confirmButton = new Button("Confirm");
  confirmButton.addClassNames("primary", "confirm");
  
  this.backButton = new Button("Back");
  backButton.addClassName("back");
  
  // Setup layout structure
  setupLayout();
  
  // Setup event handling
  setupEventHandling();
  
  // Setup footer
  setupFooter();
  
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

private void setupLayout() {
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
  
  setDialogContent(stepper.getFirstStep());
}

private void setupEventHandling() {
  nextButton.addClickListener(this::onNextClicked);
  confirmButton.addClickListener(this::onConfirmClicked);
  
  stepper.addStepSelectionListener(
      stepSelectedEvent -> {
        setDialogContent(stepSelectedEvent.getSelectedStep());
        adaptFooterButtons(stepSelectedEvent.getSelectedStep());
      });
}

private void setupFooter() {
  Button cancelButton = new Button("Cancel");
  cancelButton.addClassName("cancel");
  cancelButton.addClickListener(clickEvent -> onCancelClicked());
  
  backButton.addClickListener(this::onBackClicked);

  DialogFooter footer = getFooter();
  Div rightButtons = new Div();
  rightButtons.addClassName("footer-right-buttons-container");
  rightButtons.add(cancelButton, nextButton, confirmButton);
  footer.add(backButton, rightButtons);
  adaptFooterButtons(stepper.getFirstStep());
}
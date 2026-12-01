public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService, 
    TerminologyService terminologyService) {
  super();
  validateConstructorParameters(projectInformationService, financeService, 
      personLookupService, speciesLookupService);
  
  initializeStylesAndComponents(projectInformationService, financeService, 
      personLookupService, speciesLookupService, terminologyService);
  
  setupStepperAndSteps();
  setupFooter();
  setupEventListeners();
  
  setEscAction(it -> onCancelClicked());
}

private void validateConstructorParameters(ProjectInformationService projectInformationService,
    FinanceService financeService, PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService) {
  addClassName("add-project-dialog");
  requireNonNull(projectInformationService, "project information service must not be null");
  requireNonNull(financeService, "financeService must not be null");
  requireNonNull(personLookupService, "personLookupService must not be null");
  requireNonNull(speciesLookupService, "ontologyTermInformationService must not be null");
}

private void initializeStylesAndComponents(ProjectInformationService projectInformationService,
    FinanceService financeService, PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService, TerminologyService terminologyService) {
  this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  this.fundingInformationLayout = new FundingInformationLayout();
  this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  this.experimentalInformationLayout = new ExperimentalInformationLayout(
      speciesLookupService, terminologyService);

  stepContent = new HashMap<>();
  setHeaderTitle("Create Project");
  
  dialogContent = new Div();
  dialogContent.addClassName("layout-container");
}

private void setupStepperAndSteps() {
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
  
  setDialogContent(stepper.getFirstStep());
}

private void setupFooter() {
  nextButton = new Button("Next");
  nextButton.addClassNames("primary", "next");
  
  confirmButton = new Button("Confirm");
  confirmButton.addClassNames("primary", "confirm");
  
  Button cancelButton = new Button("Cancel");
  cancelButton.addClassName("cancel");
  
  backButton = new Button("Back");
  backButton.addClassName("back");
  
  DialogFooter footer = getFooter();
  Div rightButtons = new Div();
  rightButtons.addClassName("footer-right-buttons-container");
  rightButtons.add(cancelButton, nextButton, confirmButton);
  footer.add(backButton, rightButtons);
  
  adaptFooterButtons(stepper.getFirstStep());
}

private void setupEventListeners() {
  nextButton.addClickListener(this::onNextClicked);
  confirmButton.addClickListener(this::onConfirmClicked);
  backButton.addClickListener(this::onBackClicked);
  
  getCancelButton().addClickListener(clickEvent -> onCancelClicked());
  
  stepper.addStepSelectionListener(
      stepSelectedEvent -> {
        setDialogContent(stepSelectedEvent.getSelectedStep());
        adaptFooterButtons(stepSelectedEvent.getSelectedStep());
      });
}

private Button getCancelButton() {
  return (Button) ((Div) getFooter().getChildren()
      .filter(component -> component instanceof Div)
      .findFirst()
      .orElse(new Div()))
      .getChildren()
      .filter(component -> component instanceof Button && "Cancel".equals(((Button) component).getText()))
      .findFirst()
      .orElse(new Button());
}
public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService) {
  super();

  projectDesignLayout = new ProjectDesignLayout(
      requireNonNull(projectInformationService, "projectInformationService must not be null"),
      requireNonNull(financeService, "financeService must not be null"));
  fundingInformationLayout = new FundingInformationLayout();
  collaboratorsLayout = new CollaboratorsLayout(
      requireNonNull(personLookupService, "personLookupService must not be null"));
  experimentalInformationLayout = new ExperimentalInformationLayout(
      requireNonNull(speciesLookupService, "speciesLookupService must not be null"),
      requireNonNull(terminologyService, "terminologyService must not be null"));

  stepContent = new HashMap<>();
  dialogContent = createDialogContent();
  stepper = new Stepper(this::createArrowSpan);

  nextButton = createNextButton();
  confirmButton = createConfirmButton();
  backButton = createBackButton();

  configureDialog();

  StepIndicator firstStep = configureSteps();
  configureStepSelection();
  configureFooter();

  stepper.setSelectedStep(firstStep);
  setDialogContent(firstStep);
  adaptFooterButtons(firstStep);
  setEscAction(ignored -> onCancelClicked());
}

private Div createDialogContent() {
  Div content = new Div();
  content.addClassName("layout-container");
  return content;
}

private void configureDialog() {
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");
  add(
      generateSectionDivider(),
      stepper,
      generateSectionDivider(),
      dialogContent,
      generateSectionDivider());
}

private StepIndicator configureSteps() {
  StepIndicator firstStep = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);
  return firstStep;
}

private void configureStepSelection() {
  stepper.addStepSelectionListener(event -> {
    StepIndicator selectedStep = event.getSelectedStep();
    setDialogContent(selectedStep);
    adaptFooterButtons(selectedStep);
  });
}

private void configureFooter() {
  Button cancelButton = new Button("Cancel", ignored -> onCancelClicked());
  cancelButton.addClassName("cancel");

  Div rightButtons = new Div(cancelButton, nextButton, confirmButton);
  rightButtons.addClassName("footer-right-buttons-container");

  getFooter().add(backButton, rightButtons);
}

private Button createNextButton() {
  Button button = new Button("Next");
  button.addClassNames("primary", "next");
  button.addClickListener(this::onNextClicked);
  return button;
}

private Button createConfirmButton() {
  Button button = new Button("Confirm");
  button.addClassNames("primary", "confirm");
  button.addClickListener(this::onConfirmClicked);
  return button;
}

private Button createBackButton() {
  Button button = new Button("Back");
  button.addClassName("back");
  button.addClickListener(this::onBackClicked);
  return button;
}
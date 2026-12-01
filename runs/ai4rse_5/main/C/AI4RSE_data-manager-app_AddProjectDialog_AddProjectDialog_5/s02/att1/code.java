public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService) {
  super();

  validateDependencies(projectInformationService, financeService, personLookupService,
      speciesLookupService, terminologyService);

  projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  fundingInformationLayout = new FundingInformationLayout();
  collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  experimentalInformationLayout =
      new ExperimentalInformationLayout(speciesLookupService, terminologyService);

  stepContent = new HashMap<>();
  dialogContent = createDialogContent();
  stepper = new Stepper(this::createArrowSpan);

  nextButton = createButton("Next", "primary", "next");
  confirmButton = createButton("Confirm", "primary", "confirm");
  backButton = createButton("Back", "back");

  configureDialog();
}

private static void validateDependencies(
    ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService) {
  requireNonNull(projectInformationService, "project information service must not be null");
  requireNonNull(financeService, "finance service must not be null");
  requireNonNull(personLookupService, "person lookup service must not be null");
  requireNonNull(speciesLookupService, "species lookup service must not be null");
  requireNonNull(terminologyService, "terminology service must not be null");
}

private static Div createDialogContent() {
  Div content = new Div();
  content.addClassName("layout-container");
  return content;
}

private static Button createButton(String caption, String... classNames) {
  Button button = new Button(caption);
  button.addClassNames(classNames);
  return button;
}

private void configureDialog() {
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");

  add(generateSectionDivider(),
      stepper,
      generateSectionDivider(),
      dialogContent,
      generateSectionDivider());

  StepIndicator firstStep = configureSteps();
  configureNavigation(firstStep);
  configureFooter();
  setEscAction(ignored -> onCancelClicked());
}

private StepIndicator configureSteps() {
  StepIndicator firstStep = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);
  stepper.setSelectedStep(firstStep);
  return firstStep;
}

private void configureNavigation(StepIndicator firstStep) {
  nextButton.addClickListener(this::onNextClicked);
  confirmButton.addClickListener(this::onConfirmClicked);
  backButton.addClickListener(this::onBackClicked);

  setDialogContent(firstStep);
  adaptFooterButtons(firstStep);

  stepper.addStepSelectionListener(event -> {
    StepIndicator selectedStep = event.getSelectedStep();
    setDialogContent(selectedStep);
    adaptFooterButtons(selectedStep);
  });
}

private void configureFooter() {
  Button cancelButton = createButton("Cancel", "cancel");
  cancelButton.addClickListener(ignored -> onCancelClicked());

  Div rightButtons = new Div(cancelButton, nextButton, confirmButton);
  rightButtons.addClassName("footer-right-buttons-container");

  getFooter().add(backButton, rightButtons);
}
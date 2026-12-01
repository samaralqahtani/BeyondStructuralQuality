private ImmunopeptidomicsMeasurement toDomainUpdate(MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {
  validateMeasurementInput(measurement);
  
  var measurementDomain = findExistingMeasurement(measurement);
  updateMeasurementMetadata(measurement, measurementDomain, sampleCodeEntries);
  updateMeasurementDetails(measurement, measurementDomain);
  
  return measurementDomain;
}

private void validateMeasurementInput(MeasurementUpdateInformationIP measurement) {
  Objects.requireNonNull(measurement);
  if (measurementIdMissing(measurement)) {
    throw new MeasurementUpdateException(ErrorCode.MISSING_MEASUREMENT_ID);
  }
  if (measurementUnknown(measurement)) {
    throw new MeasurementUpdateException(ErrorCode.UNKNOWN_MEASUREMENT);
  }
  if (measurement.specificMetadata() == null || measurement.specificMetadata().isEmpty()) {
    throw new MeasurementUpdateException(ErrorCode.FAILED);
  }
}

private ImmunopeptidomicsMeasurement findExistingMeasurement(MeasurementUpdateInformationIP measurement) {
  return measurementRepository.findIPMeasurement(measurement.measurementId()).orElseThrow();
}

private void updateMeasurementMetadata(MeasurementUpdateInformationIP measurement,
    ImmunopeptidomicsMeasurement measurementDomain, List<SampleIdCodeEntry> sampleCodeEntries) {
  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
}

private void updateMeasurementDetails(MeasurementUpdateInformationIP measurement,
    ImmunopeptidomicsMeasurement measurementDomain) {
  var organisation = getValidOrganisation(measurement.organisationId());
  var msDevice = getValidMsDevice(measurement.instrumentCURIE());
  var method = createMethodMetadata(measurement);
  
  measurementDomain.setOrganisation(organisation);
  measurementDomain.updateMethod(method);
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());
}

private Organisation getValidOrganisation(String organisationId) {
  return organisationLookupService.organisation(organisationId)
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID));
}

private OntologyTerm getValidMsDevice(String instrumentCURIE) {
  return resolveOntologyCURI(instrumentCURIE)
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM));
}

private IPMethodMetadata createMethodMetadata(MeasurementUpdateInformationIP measurement) {
  var firstSpecific = measurement.specificMetadata().values().iterator().next();
  
  return new IPMethodMetadata(
      getValidMsDevice(measurement.instrumentCURIE()),
      measurement.instrumentName(),
      measurement.facility(),
      parseDoubleOrNull(firstSpecific.sampleMass()),
      parseDoubleOrNull(firstSpecific.sampleVolume()),
      firstSpecific.cycleFractionName(),
      firstSpecific.mhcAntibody(),
      firstSpecific.mhcTypingMethod(),
      firstSpecific.enrichmentMethod(),
      parseLocalDateOrNull(firstSpecific.prepDate()),
      parseLocalDateOrNull(firstSpecific.msRunDate()),
      firstSpecific.lcmsMethod(),
      firstSpecific.lcColumn(),
      firstSpecific.dataAcquisition(),
      firstSpecific.massRange(),
      parseIntegerOrNull(firstSpecific.retentionTimeRange()),
      firstSpecific.chargeRange(),
      firstSpecific.ionMobilityRange(),
      firstSpecific.comment()
  );
}
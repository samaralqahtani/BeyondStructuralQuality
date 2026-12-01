private ImmunopeptidomicsMeasurement toDomainUpdate(MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {
  validateMeasurementInput(measurement);
  
  var measurementDomain = findExistingMeasurement(measurement);
  updateMeasurementMetadata(measurement, measurementDomain, sampleCodeEntries);
  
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
  
  var organisation = lookupOrganisation(measurement.organisationId());
  measurementDomain.setOrganisation(organisation);
  
  var instrument = resolveInstrument(measurement.instrumentCURIE());
  
  var firstSpecific = measurement.specificMetadata().values().iterator().next();
  var method = createMethodMetadata(measurement, firstSpecific, instrument);
  
  measurementDomain.updateMethod(method);
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());
}

private Organisation lookupOrganisation(String organisationId) {
  return organisationLookupService.organisation(organisationId)
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID));
}

private OntologyTerm resolveInstrument(String instrumentCURIE) {
  return resolveOntologyCURI(instrumentCURIE)
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM));
}

private IPMethodMetadata createMethodMetadata(MeasurementUpdateInformationIP measurement,
    SpecificMetadataIP firstSpecific, OntologyTerm instrument) {
  return new IPMethodMetadata(
      instrument,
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
private ImmunopeptidomicsMeasurement toDomainUpdate(MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {
  validateMeasurementInput(measurement);
  
  var measurementDomain = findExistingMeasurement(measurement);
  updateMeasurementMetadata(measurementDomain, measurement, sampleCodeEntries);
  updateMeasurementDetails(measurementDomain, measurement);
  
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

private void updateMeasurementMetadata(ImmunopeptidomicsMeasurement measurementDomain,
    MeasurementUpdateInformationIP measurement, List<SampleIdCodeEntry> sampleCodeEntries) {
  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
  
  var organisationQuery = organisationLookupService.organisation(measurement.organisationId());
  if (organisationQuery.isEmpty()) {
    throw new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID);
  }
  measurementDomain.setOrganisation(organisationQuery.get());
  
  var msDeviceQuery = resolveOntologyCURI(measurement.instrumentCURIE());
  if (msDeviceQuery.isEmpty()) {
    throw new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM);
  }
  
  var firstSpecific = measurement.specificMetadata().values().iterator().next();
  var method = new IPMethodMetadata(
      msDeviceQuery.get(),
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
  
  measurementDomain.updateMethod(method);
}

private void updateMeasurementDetails(ImmunopeptidomicsMeasurement measurementDomain,
    MeasurementUpdateInformationIP measurement) {
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());
}
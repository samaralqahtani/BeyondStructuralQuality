private ImmunopeptidomicsMeasurement toDomainUpdate(MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {
  Objects.requireNonNull(measurement);
  validateMeasurementInput(measurement);
  
  var measurementDomain = measurementRepository.findIPMeasurement(
      measurement.measurementId()).orElseThrow();
      
  updateMeasurementMetadata(measurement, sampleCodeEntries, measurementDomain);
  updateMeasurementDetails(measurement, measurementDomain);
  
  return measurementDomain;
}

private void validateMeasurementInput(MeasurementUpdateInformationIP measurement) {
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

private void updateMeasurementMetadata(MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries, 
    ImmunopeptidomicsMeasurement measurementDomain) {
  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
      
  var organisationQuery = organisationLookupService.organisation(
      measurement.organisationId());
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

private void updateMeasurementDetails(MeasurementUpdateInformationIP measurement,
    ImmunopeptidomicsMeasurement measurementDomain) {
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());
}
private ImmunopeptidomicsMeasurement toDomainUpdate(
    MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {

  validateMeasurement(measurement);

  var measurementDomain = measurementRepository.findIPMeasurement(
      measurement.measurementId()).orElseThrow();

  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));

  var organisation = requirePresent(
      organisationLookupService.organisation(measurement.organisationId()),
      ErrorCode.UNKNOWN_ORGANISATION_ROR_ID);

  var method = createMethodMetadata(measurement);

  measurementDomain.setOrganisation(organisation);
  measurementDomain.updateMethod(method);
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());

  return measurementDomain;
}

private void validateMeasurement(MeasurementUpdateInformationIP measurement) {
  Objects.requireNonNull(measurement);

  if (measurementIdMissing(measurement)) {
    throw new MeasurementUpdateException(ErrorCode.MISSING_MEASUREMENT_ID);
  }
  if (measurementUnknown(measurement)) {
    throw new MeasurementUpdateException(ErrorCode.UNKNOWN_MEASUREMENT);
  }
}

private IPMethodMetadata createMethodMetadata(
    MeasurementUpdateInformationIP measurement) {

  var msDevice = requirePresent(
      resolveOntologyCURI(measurement.instrumentCURIE()),
      ErrorCode.UNKNOWN_ONTOLOGY_TERM);

  var specificMetadata = measurement.specificMetadata();
  if (specificMetadata == null || specificMetadata.isEmpty()) {
    throw new MeasurementUpdateException(ErrorCode.FAILED);
  }

  var firstSpecific = specificMetadata.values().iterator().next();

  return new IPMethodMetadata(
      msDevice,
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
      firstSpecific.comment());
}

private <T> T requirePresent(Optional<T> value, ErrorCode errorCode) {
  return value.orElseThrow(() -> new MeasurementUpdateException(errorCode));
}
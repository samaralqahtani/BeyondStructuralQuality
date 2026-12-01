private ImmunopeptidomicsMeasurement toDomainUpdate(
    MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {

  Objects.requireNonNull(measurement);
  validateMeasurement(measurement);

  var measurementDomain = measurementRepository.findIPMeasurement(measurement.measurementId())
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_MEASUREMENT));

  var organisation = requireResolved(
      organisationLookupService.organisation(measurement.organisationId()),
      ErrorCode.UNKNOWN_ORGANISATION_ROR_ID);

  var methodMetadata = createMethodMetadata(measurement);

  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
  measurementDomain.setOrganisation(organisation);
  measurementDomain.updateMethod(methodMetadata);
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());

  return measurementDomain;
}

private void validateMeasurement(MeasurementUpdateInformationIP measurement) {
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

private IPMethodMetadata createMethodMetadata(MeasurementUpdateInformationIP measurement) {
  var msDevice = requireResolved(
      resolveOntologyCURI(measurement.instrumentCURIE()),
      ErrorCode.UNKNOWN_ONTOLOGY_TERM);
  var metadata = measurement.specificMetadata().values().iterator().next();

  return new IPMethodMetadata(
      msDevice,
      measurement.instrumentName(),
      measurement.facility(),
      parseDoubleOrNull(metadata.sampleMass()),
      parseDoubleOrNull(metadata.sampleVolume()),
      metadata.cycleFractionName(),
      metadata.mhcAntibody(),
      metadata.mhcTypingMethod(),
      metadata.enrichmentMethod(),
      parseLocalDateOrNull(metadata.prepDate()),
      parseLocalDateOrNull(metadata.msRunDate()),
      metadata.lcmsMethod(),
      metadata.lcColumn(),
      metadata.dataAcquisition(),
      metadata.massRange(),
      parseIntegerOrNull(metadata.retentionTimeRange()),
      metadata.chargeRange(),
      metadata.ionMobilityRange(),
      metadata.comment());
}

private <T> T requireResolved(java.util.Optional<T> result, ErrorCode errorCode) {
  return result.orElseThrow(() -> new MeasurementUpdateException(errorCode));
}
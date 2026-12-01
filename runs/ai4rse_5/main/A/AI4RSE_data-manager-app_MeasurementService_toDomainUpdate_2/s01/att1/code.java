private ImmunopeptidomicsMeasurement toDomainUpdate(
    MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {

  validateMeasurementUpdate(measurement);

  var measurementDomain = measurementRepository.findIPMeasurement(measurement.measurementId())
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_MEASUREMENT));

  var organisation = organisationLookupService.organisation(measurement.organisationId())
      .orElseThrow(() ->
          new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID));

  var methodMetadata = createMethodMetadata(measurement);

  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
  measurementDomain.setOrganisation(organisation);
  measurementDomain.updateMethod(methodMetadata);
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());

  return measurementDomain;
}

private void validateMeasurementUpdate(MeasurementUpdateInformationIP measurement) {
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

private IPMethodMetadata createMethodMetadata(MeasurementUpdateInformationIP measurement) {
  var msDevice = resolveOntologyCURI(measurement.instrumentCURIE())
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM));

  var specificMetadata = measurement.specificMetadata().values().iterator().next();

  return new IPMethodMetadata(
      msDevice,
      measurement.instrumentName(),
      measurement.facility(),
      parseDoubleOrNull(specificMetadata.sampleMass()),
      parseDoubleOrNull(specificMetadata.sampleVolume()),
      specificMetadata.cycleFractionName(),
      specificMetadata.mhcAntibody(),
      specificMetadata.mhcTypingMethod(),
      specificMetadata.enrichmentMethod(),
      parseLocalDateOrNull(specificMetadata.prepDate()),
      parseLocalDateOrNull(specificMetadata.msRunDate()),
      specificMetadata.lcmsMethod(),
      specificMetadata.lcColumn(),
      specificMetadata.dataAcquisition(),
      specificMetadata.massRange(),
      parseIntegerOrNull(specificMetadata.retentionTimeRange()),
      specificMetadata.chargeRange(),
      specificMetadata.ionMobilityRange(),
      specificMetadata.comment());
}
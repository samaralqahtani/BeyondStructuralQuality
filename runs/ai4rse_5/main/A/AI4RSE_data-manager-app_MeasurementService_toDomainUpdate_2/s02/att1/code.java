private ImmunopeptidomicsMeasurement toDomainUpdate(
    MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {

  Objects.requireNonNull(measurement);
  validateMeasurement(measurement);

  var measurementDomain = measurementRepository.findIPMeasurement(measurement.measurementId())
      .orElseThrow();

  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
  measurementDomain.setOrganisation(resolveOrganisation(measurement));
  measurementDomain.updateMethod(createMethodMetadata(measurement));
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
}

private Organisation resolveOrganisation(MeasurementUpdateInformationIP measurement) {
  return organisationLookupService.organisation(measurement.organisationId())
      .orElseThrow(() ->
          new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID));
}

private IPMethodMetadata createMethodMetadata(MeasurementUpdateInformationIP measurement) {
  var msDevice = resolveOntologyCURI(measurement.instrumentCURIE())
      .orElseThrow(() ->
          new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM));

  var specificMetadata = Optional.ofNullable(measurement.specificMetadata())
      .filter(metadata -> !metadata.isEmpty())
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.FAILED));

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
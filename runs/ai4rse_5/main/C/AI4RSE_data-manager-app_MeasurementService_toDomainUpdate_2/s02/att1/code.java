private ImmunopeptidomicsMeasurement toDomainUpdate(
    MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {

  validateMeasurementUpdate(measurement);

  var measurementDomain = measurementRepository.findIPMeasurement(measurement.measurementId())
      .orElseThrow();

  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));

  var organisation = organisationLookupService.organisation(measurement.organisationId())
      .orElseThrow(() ->
          new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID));

  var methodMetadata = createMethodMetadata(measurement);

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
}

private IPMethodMetadata createMethodMetadata(
    MeasurementUpdateInformationIP measurement) {

  var msDevice = resolveOntologyCURI(measurement.instrumentCURIE())
      .orElseThrow(() ->
          new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM));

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
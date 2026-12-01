private ImmunopeptidomicsMeasurement toDomainUpdate(MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {
  Objects.requireNonNull(measurement);
  if (measurementIdMissing(measurement)) {
    throw new MeasurementUpdateException(ErrorCode.MISSING_MEASUREMENT_ID);
  }
  if (measurementUnknown(measurement)) {
    throw new MeasurementUpdateException(ErrorCode.UNKNOWN_MEASUREMENT);
  }

  var measurementDomain = measurementRepository.findIPMeasurement(
      measurement.measurementId()).orElseThrow();
  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
      
  if (measurement.specificMetadata() == null || measurement.specificMetadata().isEmpty()) {
    throw new MeasurementUpdateException(ErrorCode.FAILED);
  }
  
  var organisationQuery = organisationLookupService.organisation(
      measurement.organisationId());
  if (organisationQuery.isEmpty()) {
    throw new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID);
  }

  var msDeviceQuery = resolveOntologyCURI(measurement.instrumentCURIE());
  if (msDeviceQuery.isEmpty()) {
    throw new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM);
  }

  // Extract specific metadata fields from the first entry for method-level metadata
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

  measurementDomain.setOrganisation(organisationQuery.get());
  measurementDomain.updateMethod(method);
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());
  return measurementDomain;
}
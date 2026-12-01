private ImmunopeptidomicsMeasurement toDomainUpdate(MeasurementUpdateInformationIP measurement,
    List<SampleIdCodeEntry> sampleCodeEntries) {
  Objects.requireNonNull(measurement);
  validateMeasurement(measurement);

  var measurementDomain = fetchMeasurementDomain(measurement);
  updateSpecificMetadata(measurementDomain, measurement, sampleCodeEntries);

  var organisation = fetchOrganisation(measurement.organisationId());
  var msDevice = fetchMsDevice(measurement.instrumentCURIE());

  var method = createMethodMetadata(measurement, msDevice);
  updateMeasurementDomain(measurementDomain, measurement, organisation, method);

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

private ImmunopeptidomicsMeasurement fetchMeasurementDomain(MeasurementUpdateInformationIP measurement) {
  return measurementRepository.findIPMeasurement(measurement.measurementId())
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_MEASUREMENT));
}

private void updateSpecificMetadata(ImmunopeptidomicsMeasurement measurementDomain,
    MeasurementUpdateInformationIP measurement, List<SampleIdCodeEntry> sampleCodeEntries) {
  measurementDomain.setSpecificMetadata(
      convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
}

private Organisation fetchOrganisation(String organisationId) {
  return organisationLookupService.organisation(organisationId)
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID));
}

private OntologyTerm fetchMsDevice(String instrumentCURIE) {
  return resolveOntologyCURI(instrumentCURIE)
      .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM));
}

private IPMethodMetadata createMethodMetadata(MeasurementUpdateInformationIP measurement, OntologyTerm msDevice) {
  var firstSpecific = getFirstSpecificMetadata(measurement);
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
      firstSpecific.comment()
  );
}

private SpecificMetadata getFirstSpecificMetadata(MeasurementUpdateInformationIP measurement) {
  return measurement.specificMetadata().values().iterator().next();
}

private void updateMeasurementDomain(ImmunopeptidomicsMeasurement measurementDomain,
    MeasurementUpdateInformationIP measurement, Organisation organisation, IPMethodMetadata method) {
  measurementDomain.setOrganisation(organisation);
  measurementDomain.updateMethod(method);
  measurementDomain.setMeasurementName(measurement.measurementName());
  measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());
}
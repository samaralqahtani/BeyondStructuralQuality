private ImmunopeptidomicsMeasurement toDomainUpdate(MeasurementUpdateInformationIP measurement,
                                                    List<SampleIdCodeEntry> sampleCodeEntries) {
    validateMeasurement(measurement);

    var measurementDomain = fetchMeasurementDomain(measurement);
    measurementDomain.setSpecificMetadata(
        convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));

    var organisation = fetchOrganisation(measurement.organisationId());
    var msDevice = fetchMsDevice(measurement.instrumentCURIE());

    var method = createIPMethodMetadata(measurement, msDevice);
    updateMeasurementDomain(measurementDomain, measurement, organisation, method);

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
    if (measurement.specificMetadata() == null || measurement.specificMetadata().isEmpty()) {
        throw new MeasurementUpdateException(ErrorCode.FAILED);
    }
}

private ImmunopeptidomicsMeasurement fetchMeasurementDomain(MeasurementUpdateInformationIP measurement) {
    return measurementRepository.findIPMeasurement(measurement.measurementId())
        .orElseThrow();
}

private Organisation fetchOrganisation(String organisationId) {
    return organisationLookupService.organisation(organisationId)
        .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID));
}

private String fetchMsDevice(String instrumentCURIE) {
    return resolveOntologyCURI(instrumentCURIE)
        .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM));
}

private IPMethodMetadata createIPMethodMetadata(MeasurementUpdateInformationIP measurement, String msDevice) {
    var firstSpecific = measurement.specificMetadata().values().iterator().next();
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

private void updateMeasurementDomain(ImmunopeptidomicsMeasurement measurementDomain,
                                     MeasurementUpdateInformationIP measurement,
                                     Organisation organisation,
                                     IPMethodMetadata method) {
    measurementDomain.setOrganisation(organisation);
    measurementDomain.updateMethod(method);
    measurementDomain.setMeasurementName(measurement.measurementName());
    measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());
}
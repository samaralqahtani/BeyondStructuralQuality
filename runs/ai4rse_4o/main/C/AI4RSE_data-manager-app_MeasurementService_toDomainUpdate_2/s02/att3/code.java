private ImmunopeptidomicsMeasurement toDomainUpdate(MeasurementUpdateInformationIP measurement,
      List<SampleIdCodeEntry> sampleCodeEntries) {
    Objects.requireNonNull(measurement);

    validateMeasurement(measurement);

    var measurementDomain = fetchMeasurementDomain(measurement);
    updateSpecificMetadata(measurement, sampleCodeEntries, measurementDomain);

    var organisation = fetchOrganisation(measurement);
    measurementDomain.setOrganisation(organisation);

    var msDevice = fetchMsDevice(measurement);

    var method = createMethodMetadata(measurement, msDevice);
    measurementDomain.updateMethod(method);

    updateMeasurementDomain(measurement, measurementDomain);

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

private void updateSpecificMetadata(MeasurementUpdateInformationIP measurement, 
                                    List<SampleIdCodeEntry> sampleCodeEntries, 
                                    ImmunopeptidomicsMeasurement measurementDomain) {
    measurementDomain.setSpecificMetadata(
        convertSpecificMetadataIP(measurement.specificMetadata(), sampleCodeEntries));
}

private Organisation fetchOrganisation(MeasurementUpdateInformationIP measurement) {
    return organisationLookupService.organisation(measurement.organisationId())
        .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ORGANISATION_ROR_ID));
}

private OntologyTerm fetchMsDevice(MeasurementUpdateInformationIP measurement) {
    return resolveOntologyCURI(measurement.instrumentCURIE())
        .orElseThrow(() -> new MeasurementUpdateException(ErrorCode.UNKNOWN_ONTOLOGY_TERM));
}

private IPMethodMetadata createMethodMetadata(MeasurementUpdateInformationIP measurement, OntologyTerm msDevice) {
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

private void updateMeasurementDomain(MeasurementUpdateInformationIP measurement, ImmunopeptidomicsMeasurement measurementDomain) {
    measurementDomain.setMeasurementName(measurement.measurementName());
    measurementDomain.setSamplePoolGroup(measurement.samplePoolGroup());
}
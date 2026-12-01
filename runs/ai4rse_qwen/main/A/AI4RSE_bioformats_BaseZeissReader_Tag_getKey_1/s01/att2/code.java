import java.util.HashMap;
import java.util.Map;

protected String getKey(int tagID) {
    return getTagNameMap().getOrDefault(tagID, "tag_ID_" + tagID);
}

private Map<Integer, String> getTagNameMap() {
    if (tagNameMap == null) {
        tagNameMap = createTagNameMap();
    }
    return tagNameMap;
}

private Map<Integer, String> tagNameMap;

private Map<Integer, String> createTagNameMap() {
    Map<Integer, String> map = new HashMap<>();
    
    // Invalid tag
    map.put(-1, "INVALID");
    
    // Compression and image data tags
    map.put(222, "Compression");
    map.put(257, "DateMappingTable");
    map.put(258, "BlackValue");
    map.put(259, "WhiteValue");
    map.put(260, "ImageDataMappingAutoRange");
    map.put(261, "Thumbnail");
    map.put(262, "GammaValue");
    map.put(264, "ImageOverExposure");
    map.put(265, "ImageRelativeTime1");
    map.put(266, "ImageRelativeTime2");
    map.put(267, "ImageRelativeTime3");
    map.put(268, "ImageRelativeTime4");
    map.put(300, "ImageRelativeTime");
    map.put(301, "ImageBaseTime1");
    map.put(302, "ImageBaseTime2");
    map.put(303, "ImageBaseTime3");
    map.put(305, "ImageBaseTime4");
    map.put(333, "RelFocusPosition1");
    map.put(334, "RelFocusPosition2");
    
    // Image properties tags
    map.put(513, "ObjectType");
    map.put(515, "ImageWidth");
    map.put(516, "ImageHeight");
    map.put(517, "Number Raw Count");
    map.put(518, "PixelType");
    map.put(519, "NumberOfRawImages");
    map.put(520, "ImageSize");
    map.put(521, "CompressionFactorForSave");
    map.put(522, "DocumentSaveFlags");
    map.put(523, "Acquisition pause annotation");
    map.put(530, "Document Subtype");
    map.put(531, "Acquisition Bit Depth");
    map.put(532, "Image Memory Usage (RAM)");
    map.put(534, "Z-Stack single representative");
    
    // Scaling tags
    map.put(769, "Scale Factor for X");
    map.put(770, "Scale Unit for X");
    map.put(771, "Scale Width");
    map.put(772, "Scale Factor for Y");
    map.put(773, "Scale Unit for Y");
    map.put(774, "Scale Height");
    map.put(775, "Scale Factor for Z");
    map.put(776, "Scale Unit for Z");
    map.put(777, "Scale Depth");
    map.put(778, "Scaling Parent");
    
    // Metadata tags
    map.put(1001, "Date");
    map.put(1002, "Code");
    map.put(1003, "Source");
    map.put(1004, "Message");
    map.put(1025, "Camera Acquisition Time");
    map.put(1026, "8-bit Acquisition");
    map.put(1027, "Camera Bit Depth");
    map.put(1029, "MonoReferenceLow");
    map.put(1030, "MonoReferenceHigh");
    map.put(1031, "RedReferenceLow");
    map.put(1032, "RedReferenceHigh");
    map.put(1033, "GreenReferenceLow");
    map.put(1034, "GreenReferenceHigh");
    map.put(1035, "BlueReferenceLow");
    map.put(1036, "BlueReferenceHigh");
    map.put(1041, "FrameGrabber Name");
    map.put(1042, "Camera");
    map.put(1044, "CameraTriggerSignalType");
    map.put(1045, "CameraTriggerEnable");
    map.put(1046, "GrabberTimeout");
    map.put(1047, "Camera Acquisition Time");
    
    // Multi-channel tags
    map.put(1281, "MultiChannelEnabled");
    map.put(1282, "MultiChannel Color");
    map.put(1283, "MultiChannel Weight");
    map.put(1284, "Channel Name");
    
    // Document information tags
    map.put(1536, "DocumentInformationGroup");
    map.put(1537, "Title"); // Will be overridden in context-specific logic
    map.put(1538, "Author");
    map.put(1539, "Keywords");
    map.put(1540, "Comments");
    map.put(1541, "SampleID");
    map.put(1542, "Subject");
    map.put(1543, "RevisionNumber");
    map.put(1544, "Save Folder");
    map.put(1545, "FileLink");
    map.put(1546, "Document Type");
    map.put(1547, "Storage Media");
    map.put(1548, "File ID");
    map.put(1549, "Reference");
    map.put(1550, "File Date");
    map.put(1551, "File Size");
    map.put(1553, "Filename");
    
    // Project and user tags
    map.put(1792, "ProjectGroup");
    map.put(1793, "Acquisition Date");
    map.put(1794, "Last modified by");
    map.put(1795, "User Company");
    map.put(1796, "User Company Logo");
    map.put(1797, "Image");
    map.put(1800, "User ID");
    map.put(1801, "User Name");
    map.put(1802, "User City");
    map.put(1803, "User Address");
    map.put(1804, "User Country");
    map.put(1805, "User Phone");
    map.put(1806, "User Fax");
    
    // Microscope tags
    map.put(2049, "Objective Name");
    map.put(2050, "Optovar");
    map.put(2051, "Reflector");
    map.put(2052, "Condenser Contrast");
    map.put(2053, "Transmitted Light Filter 1");
    map.put(2054, "Transmitted Light Filter 2");
    map.put(2055, "Reflected Light Shutter");
    map.put(2056, "Condenser Front Lens");
    map.put(2057, "Excitation Filter Name");
    map.put(2060, "Transmitted Light Fieldstop Aperture");
    map.put(2061, "Reflected Light Aperture");
    map.put(2062, "Condenser N.A.");
    map.put(2063, "Light Path");
    map.put(2064, "HalogenLampOn");
    map.put(2065, "Halogen Lamp Mode");
    map.put(2066, "Halogen Lamp Voltage");
    map.put(2068, "Fluorescence Lamp Level");
    map.put(2069, "Fluorescence Lamp Intensity");
    map.put(2070, "LightManagerEnabled");
    map.put(2071, "tag_ID_2071");
    map.put(2072, "Focus Position");
    map.put(2073, "Stage Position X");
    map.put(2074, "Stage Position Y");
    map.put(2075, "Microscope Name");
    map.put(2076, "Objective Magnification");
    map.put(2077, "Objective N.A.");
    map.put(2078, "MicroscopeIllumination");
    map.put(2079, "External Shutter 1");
    map.put(2080, "External Shutter 2");
    map.put(2081, "External Shutter 3");
    map.put(2082, "External Filter Wheel 1 Name");
    map.put(2083, "External Filter Wheel 2 Name");
    map.put(2084, "Parfocal Correction");
    map.put(2086, "External Shutter 4");
    map.put(2087, "External Shutter 5");
    map.put(2088, "External Shutter 6");
    map.put(2089, "External Filter Wheel 3 Name");
    map.put(2090, "External Filter Wheel 4 Name");
    map.put(2103, "Objective Turret Position");
    map.put(2104, "Objective Contrast Method");
    map.put(2105, "Objective Immersion Type");
    map.put(2107, "Reflector Position");
    map.put(2109, "Transmitted Light Filter 1 Position");
    map.put(2110, "Transmitted Light Filter 2 Position");
    map.put(2112, "Excitation Filter Position");
    map.put(2113, "Lamp Mirror Position");
    map.put(2114, "External Filter Wheel 1 Position");
    map.put(2115, "External Filter Wheel 2 Position");
    map.put(2116, "External Filter Wheel 3 Position");
    map.put(2117, "External Filter Wheel 4 Position");
    map.put(2118, "Lightmanager Mode");
    map.put(2119, "Halogen Lamp Calibration");
    map.put(2120, "CondenserNAGoSpeed");
    map.put(2121, "TransmittedLightFieldstopGoSpeed");
    map.put(2122, "OptovarGoSpeed");
    map.put(2123, "Focus calibrated");
    map.put(2124, "FocusBasicPosition");
    map.put(2125, "FocusPower");
    map.put(2126, "FocusBacklash");
    map.put(2127, "FocusMeasurementOrigin");
    map.put(2128, "FocusMeasurementDistance");
    map.put(2129, "FocusSpeed");
    map.put(2130, "FocusGoSpeed");
    map.put(2131, "FocusDistance");
    map.put(2132, "FocusInitPosition");
    map.put(2133, "Stage calibrated");
    map.put(2134, "StagePower");
    map.put(2135, "StageXBacklash");
    map.put(2136, "StageYBacklash");
    map.put(2137, "StageSpeedX");
    map.put(2138, "StageSpeedY");
    map.put(2139, "StageSpeed");
    map.put(2140, "StageGoSpeedX");
    map.put(2141, "StageGoSpeedY");
    map.put(2142, "StageStepDistanceX");
    map.put(2143, "StageStepDistanceY");
    map.put(2144, "StageInitialisationPositionX");
    map.put(2145, "StageInitialisationPositionY");
    map.put(2146, "MicroscopeMagnification");
    map.put(2147, "ReflectorMagnification");
    map.put(2148, "LampMirrorPosition");
    map.put(2149, "FocusDepth");
    map.put(2150, "MicroscopeType");
    map.put(2151, "Objective Working Distance");
    map.put(2152, "ReflectedLightApertureGoSpeed");
    map.put(2153, "External Shutter");
    map.put(2154, "ObjectiveImmersionStop");
    map.put(2155, "Focus Start Speed");
    map.put(2156, "Focus Acceleration");
    map.put(2157, "ReflectedLightFieldstop");
    map.put(2158, "ReflectedLightFieldstopGoSpeed");
    map.put(2159, "ReflectedLightFilter 1");
    map.put(2160, "ReflectedLightFilter 2");
    map.put(2161, "ReflectedLightFilter1Position");
    map.put(2162, "ReflectedLightFilter2Position");
    map.put(2163, "TransmittedLightAttenuator");
    map.put(2164, "ReflectedLightAttenuator");
    map.put(2165, "Transmitted Light Shutter");
    map.put(2166, "TransmittedLightAttenuatorGoSpeed");
    map.put(2167, "ReflectedLightAttenuatorGoSpeed");
    map.put(2176, "TransmittedLightVirtualFilterPosition");
    map.put(2177, "TransmittedLightVirtualFilter");
    map.put(2178, "ReflectedLightVirtualFilterPosition");
    map.put(2179, "ReflectedLightVirtualFilter");
    map.put(2180, "ReflectedLightHalogenLampMode");
    map.put(2181, "ReflectedLightHalogenLampVoltage");
    map.put(2182, "ReflectedLightHalogenLampColorTemperature");
    map.put(2183, "ContrastManagerMode");
    map.put(2184, "Dazzle Protection Active");
    map.put(2195, "Zoom");
    map.put(2196, "ZoomGoSpeed");
    map.put(2197, "LightZoom");
    map.put(2198, "LightZoomGoSpeed");
    map.put(2199, "LightZoomCoupled");
    map.put(2200, "TransmittedLightHalogenLampMode");
    map.put(2201, "TransmittedLightHalogenLampVoltage");
    map.put(2202, "TransmittedLightHalogenLampColorTemperature");
    map.put(2203, "Reflected Coldlight Mode");
    map.put(2204, "Reflected Coldlight Intensity");
    map.put(2205, "Reflected Coldlight Color Temperature");
    map.put(2206, "Transmitted Coldlight Mode");
    map.put(2207, "Transmitted Coldlight Intensity");
    map.put(2208, "Transmitted Coldlight Color Temperature");
    map.put(2209, "Infinityspace Portchanger Position");
    map.put(2210, "Beamsplitter Infinity Space");
    map.put(2211, "TwoTv VisCamChanger Position");
    map.put(2212, "Beamsplitter Ocular");
    map.put(2213, "TwoTv CamerasChanger Position");
    map.put(2214, "Beamsplitter Cameras");
    map.put(2215, "Ocular Shutter");
    map.put(2216, "TwoTv CamerasChangerCube");
    map.put(2217, "LightWaveLength");
    map.put(2218, "Ocular Magnification");
    map.put(2219, "Camera Adapter Magnification");
    map.put(2220, "Microscope Port");
    map.put(2221, "Ocular Total Magnification");
    map.put(2222, "Field of View");
    map.put(2223, "Ocular");
    map.put(2224, "CameraAdapter");
    map.put(2225, "StageJoystickEnabled");
    map.put(2226, "ContrastManager Contrast Method");
    map.put(2229, "CamerasChanger Beamsplitter Type");
    map.put(2235, "Rearport Slider Position");
    map.put(2236, "Rearport Source");
    map.put(2237, "Beamsplitter Type Infinity Space");
    map.put(2238, "Fluorescence Attenuator");
    map.put(2239, "Fluorescence Attenuator Position");
    map.put(2247, "tag_ID_2247");
    map.put(2252, "tag_ID_2252");
    map.put(2253, "tag_ID_2253");
    map.put(2254, "tag_ID_2254");
    map.put(2255, "tag_ID_2255");
    map.put(2256, "tag_ID_2256");
    map.put(2257, "tag_ID_2257");
    map.put(2258, "tag_ID_2258");
    map.put(2259, "tag_ID_2259");
    map.put(2260, "tag_ID_2260");
    map.put(2261, "Objective ID");
    map.put(2262, "Reflector ID");
    
    // Camera frame tags
    map.put(2307, "Camera Framestart Left");
    map.put(2308, "Camera Framestart Top");
    map.put(2309, "Camera Frame Width");
    map.put(2310, "Camera Frame Height");
    map.put(2311, "Camera Binning");
    map.put(2312, "CameraFrameFull");
    map.put(2313, "CameraFramePixelDistance");
    map.put(2318, "DataFormatUseScaling");
    map.put(2319, "CameraFrameImageOrientation");
    map.put(2320, "VideoMonochromeSignalType");
    map.put(2321, "VideoColorSignalType");
    map.put(2322, "MeteorChannelInput");
    map.put(2323, "MeteorChannelSync");
    map.put(2324, "WhiteBalanceEnabled");
    map.put(2325, "CameraWhiteBalanceRed");
    map.put(2326, "CameraWhiteBalanceGreen");
    map.put(2327, "CameraWhiteBalanceBlue");
    map.put(2331, "CameraFrameScalingFactor");
    
    // Meteor camera tags
    map.put(2562, "Meteor Camera Type");
    map.put(2564, "Exposure Time [ms]");
    map.put(2568, "CameraExposureTimeAutoCalculate");
    map.put(2569, "Meteor Gain Value");
    map.put(2571, "Meteor Gain Automatic");
    map.put(2572, "MeteorAdjustHue");
    map.put(2573, "MeteorAdjustSaturation");
    map.put(2574, "MeteorAdjustRedLow");
    map.put(2575, "MeteorAdjustGreenLow");
    map.put(2576, "Meteor Blue Low");
    map.put(2577, "MeteorAdjustRedHigh");
    map.put(2578, "MeteorAdjustGreenHigh");
    map.put(2579, "MeteorBlue High");
    map.put(2582, "CameraExposureTimeCalculationControl");
    map.put(2585, "AxioCamFadingCorrectionEnable");
    map.put(2587, "CameraLiveImage");
    map.put(2588, "CameraLiveEnabled");
    map.put(2589, "LiveImageSyncObjectName");
    map.put(2590, "CameraLiveSpeed");
    map.put(2591, "CameraImage");
    map.put(2592, "CameraImageWidth");
    map.put(2593, "CameraImageHeight");
    map.put(2594, "CameraImagePixelType");
    map.put(2595, "CameraImageShMemoryName");
    map.put(2596, "CameraLiveImageWidth");
    map.put(2597, "CameraLiveImageHeight");
    map.put(2598, "CameraLiveImagePixelType");
    map.put(2599, "CameraLiveImageShMemoryName");
    map.put(2600, "CameraLiveMaximumSpeed");
    map.put(2601, "CameraLiveBinning");
    map.put(2602, "CameraLiveGainValue");
    map.put(2603, "CameraLiveExposureTimeValue");
    map.put(2604, "CameraLiveScalingFactor");
    
    // Image index tags
    map.put(2817, "Image Index U");
    map.put(2818, "Image Index V");
    map.put(2819, "Image Index Z");
    map.put(2820, "Image Channel Index");
    map.put(2821, "Image Index T");
    map.put(2822, "ImageTile Index");
    map.put(2823, "Image acquisition Index");
    map.put(2824, "ImageCount Tiles");
    map.put(2825, "ImageCount A");
    map.put(2827, "Image Index S");
    map.put(2828, "Image Index Raw");
    map.put(2832, "Image Count Z");
    map.put(2833, "Image Count C");
    map.put(2834, "Image Count T");
    map.put(2838, "Number Rows");
    map.put(2839, "Number Columns");
    map.put(2840, "Image Count S");
    map.put(2841, "Original Stage Position X");
    map.put(2842, "Original Stage Position Y");
    
    // Layer and timing tags
    map.put(3088, "LayerDrawFlags");
    map.put(3334, "RemainingTime");
    
    // User field tags
    map.put(3585, "User Field 1");
    map.put(3586, "User Field 2");
    map.put(3587, "User Field 3");
    map.put(3588, "User Field 4");
    map.put(3589, "User Field 5");
    map.put(3590, "User Field 6");
    map.put(3591, "User Field 7");
    map.put(3592, "User Field 8");
    map.put(3593, "User Field 9");
    map.put(3594, "User Field 10");
    
    // ID tags
    map.put(3840, "ID");
    map.put(3841, "Name");
    map.put(3842, "Value");
    
    // PvCam tags
    map.put(5501, "PvCamClockingMode");
    
    // Autofocus tags
    map.put(8193, "Autofocus Status Report");
    map.put(8194, "Autofocus Position");
    map.put(8195, "Autofocus Position Offset");
    map.put(8196, "Autofocus Empty Field Threshold");
    map.put(8197, "Autofocus Calibration Name");
    map.put(8198, "Autofocus Current Calibration Item");
    
    // Additional tags
    map.put(20478, "tag_ID_20478");
    
    // AxioCam tags
    map.put(65537, "CameraFrameFullWidth");
    map.put(65538, "CameraFrameFullHeight");
    map.put(65541, "AxioCam Shutter Signal");
    map.put(65542, "AxioCam Delay Time");
    map.put(65543, "AxioCam Shutter Control");
    map.put(65544, "AxioCam BlackRefIsCalculated");
    map.put(65545, "AxioCam Black Reference");
    map.put(65547, "Camera Shading Correction");
    map.put(65550, "AxioCam Enhance Color");
    map.put(65551, "AxioCam NIR Mode");
    map.put(65552, "CameraShutterCloseDelay");
    map.put(65553, "CameraWhiteBalanceAutoCalculate");
    map.put(65556, "AxioCam NIR Mode Available");
    map.put(65557, "AxioCam Fading Correction Available");
    map.put(65559, "AxioCam Enhance Color Available");
    map.put(65565, "MeteorVideoNorm");
    map.put(65566, "MeteorAdjustWhiteReference");
    map.put(65567, "MeteorBlackReference");
    map.put(65568, "MeteorChannelInputCountMono");
    map.put(65570, "MeteorChannelInputCountRGB");
    map.put(65571, "MeteorEnableVCR");
    map.put(65572, "Meteor Brightness");
    map.put(65573, "Meteor Contrast");
    map.put(65575, "AxioCam Selector");
    map.put(65576, "AxioCam Type");
    map.put(65577, "AxioCam Info");
    map.put(65580, "AxioCam Resolution");
    map.put(65581, "AxioCam Color Model");
    map.put(65582, "AxioCam MicroScanning");
    map.put(65585, "Amplification Index");
    map.put(65586, "Device Command");
    map.put(65587, "BeamLocation");
    map.put(65588, "ComponentType");
    map.put(65589, "ControllerType");
    map.put(65590, "CameraWhiteBalanceCalculationRedPaint");
    map.put(65591, "CameraWhiteBalanceCalculationBluePaint");
    map.put(65592, "CameraWhiteBalanceSetRed");
    map.put(65593, "CameraWhiteBalanceSetGreen");
    map.put(65594, "CameraWhiteBalanceSetBlue");
    map.put(65595, "CameraWhiteBalanceSetTargetRed");
    map.put(65596, "CameraWhiteBalanceSetTargetGreen");
    map.put(65597, "CameraWhiteBalanceSetTargetBlue");
    map.put(65598, "ApotomeCamCalibrationMode");
    map.put(65599, "ApoTome Grid Position");
    map.put(65600, "ApotomeCamScannerPosition");
    map.put(65601, "ApoTome Full Phase Shift");
    map.put(65602, "ApoTome Grid Name");
    map.put(65603, "ApoTome Staining");
    map.put(65604, "ApoTome Processing Mode");
    map.put(65605, "ApotomeCamLiveCombineMode");
    map.put(65606, "ApoTome Filter Name");
    map.put(65607, "Apotome Filter Strength");
    map.put(65608, "ApotomeCamFilterHarmonics");
    map.put(65609, "ApoTome Grating Period");
    map.put(65610, "ApoTome Auto Shutter Used");
    map.put(65611, "Apotome Cam Status");
    map.put(65612, "ApotomeCamNormalize");
    map.put(65613, "ApotomeCamSettingsManager");
    map.put(65614, "DeepviewCamSupervisorMode");
    map.put(65615, "DeepView Processing");
    map.put(65616, "DeepviewCamFilterName");
    map.put(65617, "DeepviewCamStatus");
    map.put(65618, "DeepviewCamSettingsManager");
    map.put(65619, "DeviceScalingName");
    map.put(65620, "CameraShadingIsCalculated");
    map.put(65621, "CameraShadingCalculationName");
    map.put(65622, "CameraShadingAutoCalculate");
    map.put(65623, "CameraTriggerAvailable");
    map.put(65626, "CameraShutterAvailable");
    map.put(65627, "AxioCam ShutterMicroScanningEnable");
    map.put(65628, "ApotomeCamLiveFocus");
    map.put(65629, "DeviceInitStatus");
    map.put(65630, "DeviceErrorStatus");
    map.put(65631, "ApotomeCamSliderInGridPosition");
    map.put(65632, "Orca NIR Mode Used");
    map.put(65633, "Orca Analog Gain");
    map.put(65634, "Orca Analog Offset");
    map.put(65635, "Orca Binning");
    map.put(65636, "Orca Bit Depth");
    map.put(65637, "ApoTome Averaging Count");
    map.put(65638, "DeepView DoF");
    map.put(65639, "DeepView EDoF");
    map.put(65643, "DeepView Slider Name");
    map.put(65651, "tag_ID_65651");
    map.put(65652, "tag_ID_65652");
    map.put(65655, "DeepView Slider Name");
    map.put(65657, "tag_ID_65657");
    map.put(65658, "tag_ID_65658");
    map.put(65661, "tag_ID_65661");
    map.put(65662, "tag_ID_65662");
    
    // Special tags
    map.put(5439491, "Acquisition Software");
    map.put(16777488, "Excitation Wavelength");
    map.put(16777489, "Emission Wavelength");
    map.put(101515267, "File Name");
    map.put(101253123, "Image Name");
    map.put(101777411, "Image Name");
    
    return map;
}
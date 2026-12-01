protected String getKey(int tagID) {
  switch (tagID) {
    case -1: return "INVALID";
    case 222: return "Compression";
    case 257: return "DateMappingTable";
    case 258: return "BlackValue"; // "Black Value"
    case 259: return "WhiteValue"; // "White Value"
    case 260: return "ImageDataMappingAutoRange";
    case 261: return "Thumbnail"; // "Image Thumbnail"
    case 262: return "GammaValue"; // "Gamma Value"
    case 264: return "ImageOverExposure";
    case 265: return "ImageRelativeTime1";
    case 266: return "ImageRelativeTime2";
    case 267: return "ImageRelativeTime3";
    case 268: return "ImageRelativeTime4";
    case 300: return "ImageRelativeTime";
    case 301: return "ImageBaseTime1"; // Also "ImageBaseTimeFirst"
    case 302: return "ImageBaseTime2";
    case 303: return "ImageBaseTime3";
    case 305: return "ImageBaseTime4";
    case 333: return "RelFocusPosition1";
    case 334: return "RelFocusPosition2";
    case 513: return "ObjectType";
    case 515: return "ImageWidth"; // "Image Width (Pixel)"
    case 516: return "ImageHeight"; // "Image Height (Pixel)"
    case 517: return "Number Raw Count"; // "ImageCountRaw"
    case 518: return "PixelType"; // "Pixel Type"
    case 519: return "NumberOfRawImages"; // "Number Raw Images"
    case 520: return "ImageSize"; // "Image Size"
    case 521: return "CompressionFactorForSave";
    case 522: return "DocumentSaveFlags";
    case 523: return "Acquisition pause annotation";
    case 530: return "Document Subtype";
    case 531: return "Acquisition Bit Depth";
    case 532: return "Image Memory Usage (RAM)";
    case 534: return "Z-Stack single representative";
    case 769: return "Scale Factor for X";
    case 770: return "Scale Unit for X";
    case 771: return "Scale Width";
    case 772: return "Scale Factor for Y";
    case 773: return "Scale Unit for Y";
    case 774: return "Scale Height";
    case 775: return "Scale Factor for Z";
    case 776: return "Scale Unit for Z";
    case 777: return "Scale Depth";
    case 778: return "Scaling Parent";
    case 1001: return "Date";
    case 1002: return "Code";
    case 1003: return "Source";
    case 1004: return "Message";
    case 1025: return "Camera Acquisition Time"; // Also "Acquisition Date" in older AxioVision versions, and "CameraImageAcquisitionTime" in the spec.  Double for ZVI, nonportable date string for TIFF.
    case 1026: return "8-bit Acquisition";
    case 1027: return "Camera Bit Depth";
    case 1029: return "MonoReferenceLow";
    case 1030: return "MonoReferenceHigh";
    case 1031: return "RedReferenceLow";
    case 1032: return "RedReferenceHigh";
    case 1033: return "GreenReferenceLow";
    case 1034: return "GreenReferenceHigh";
    case 1035: return "BlueReferenceLow";
    case 1036: return "BlueReferenceHigh";
    case 1041: return "FrameGrabber Name"; // "Framegrabber Name" in spec.
    case 1042: return "Camera";
    case 1044: return "CameraTriggerSignalType";
    case 1045: return "CameraTriggerEnable";
    case 1046: return "GrabberTimeout";
    case 1047: return "Camera Acquisition Time"; // Undocumented in spec., but appears to be 1025 as string double value.  Avoids the need for fragile date parsing.
    case 1281: return "MultiChannelEnabled";
    case 1282: return "MultiChannel Color"; // False colour for the channel; "Multichannel Colour" in spec.
    case 1283: return "MultiChannel Weight"; // False colour weighting; "Multichannel Weight" in spec.
    case 1284: return "Channel Name";
    case 1536: return "DocumentInformationGroup";
    case 1537: return getContextSpecificKey();
    case 1538: return "Author";
    case 1539: return "Keywords";
    case 1540: return "Comments";
    case 1541: return "SampleID";
    case 1542: return "Subject";
    case 1543: return "RevisionNumber";
    case 1544: return "Save Folder";
    case 1545: return "FileLink";
    case 1546: return "Document Type";
    case 1547: return "Storage Media";
    case 1548: return "File ID";
    case 1549: return "Reference";
    case 1550: return "File Date";
    case 1551: return "File Size";
    case 1553: return "Filename";
    case 1792: return "ProjectGroup";
    case 1793: return "Acquisition Date";
    case 1794: return "Last modified by";
    case 1795: return "User Company";
    case 1796: return "User Company Logo";
    case 1797: return "Image";
    case 1800: return "User ID";
    case 1801: return "User Name";
    case 1802: return "User City";
    case 1803: return "User Address";
    case 1804: return "User Country";
    case 1805: return "User Phone";
    case 1806: return "User Fax";
    case 2049: return "Objective Name";
    case 2050: return "Optovar";
    case 2051: return "Reflector";
    case 2052: return "Condenser Contrast";
    case 2053: return "Transmitted Light Filter 1";
    case 2054: return "Transmitted Light Filter 2";
    case 2055: return "Reflected Light Shutter";
    case 2056: return "Condenser Front Lens";
    case 2057: return "Excitation Filter Name"; // "Excitation Filer Name" in the spec, but must be a typo.
    case 2060: return "Transmitted Light Fieldstop Aperture";
    case 2061: return "Reflected Light Aperture";
    case 2062: return "Condenser N.A.";
    case 2063: return "Light Path";
    case 2064: return "HalogenLampOn";
    case 2065: return "Halogen Lamp Mode";
    case 2066: return "Halogen Lamp Voltage";
    case 2068: return "Fluorescence Lamp Level";
    case 2069: return "Fluorescence Lamp Intensity";
    case 2070: return "LightManagerEnabled"; // "Light Manager is Enabled" in spec.
    case 2071: return "tag_ID_2071"; // Undocumented in spec.
    case 2072: return "Focus Position";
    case 2073: return "Stage Position X";
    case 2074: return "Stage Position Y";
    case 2075: return "Microscope Name";
    case 2076: return "Objective Magnification";
    case 2077: return "Objective N.A.";
    case 2078: return "MicroscopeIllumination"; // "Microscope Illumination" in spec.
    case 2079: return "External Shutter 1";
    case 2080: return "External Shutter 2";
    case 2081: return "External Shutter 3";
    case 2082: return "External Filter Wheel 1 Name";
    case 2083: return "External Filter Wheel 2 Name";
    case 2084: return "Parfocal Correction";
    case 2086: return "External Shutter 4";
    case 2087: return "External Shutter 5";
    case 2088: return "External Shutter 6";
    case 2089: return "External Filter Wheel 3 Name";
    case 2090: return "External Filter Wheel 4 Name";
    case 2103: return "Objective Turret Position";
    case 2104: return "Objective Contrast Method";
    case 2105: return "Objective Immersion Type";
    case 2107: return "Reflector Position";
    case 2109: return "Transmitted Light Filter 1 Position";
    case 2110: return "Transmitted Light Filter 2 Position";
    case 2112: return "Excitation Filter Position";
    case 2113: return "Lamp Mirror Position";
    case 2114: return "External Filter Wheel 1 Position";
    case 2115: return "External Filter Wheel 2 Position";
    case 2116: return "External Filter Wheel 3 Position";
    case 2117: return "External Filter Wheel 4 Position";
    case 2118: return "Lightmanager Mode";
    case 2119: return "Halogen Lamp Calibration";
    case 2120: return "CondenserNAGoSpeed";
    case 2121: return "TransmittedLightFieldstopGoSpeed";
    case 2122: return "OptovarGoSpeed";
    case 2123: return "Focus calibrated";
    case 2124: return "FocusBasicPosition";
    case 2125: return "FocusPower";
    case 2126: return "FocusBacklash";
    case 2127: return "FocusMeasurementOrigin";
    case 2128: return "FocusMeasurementDistance";
    case 2129: return "FocusSpeed";
    case 2130: return "FocusGoSpeed";
    case 2131: return "FocusDistance"; // "Focus Distance" in spec
    case 2132: return "FocusInitPosition";
    case 2133: return "Stage calibrated";
    case 2134: return "StagePower";
    case 2135: return "StageXBacklash";
    case 2136: return "StageYBacklash";
    case 2137: return "StageSpeedX"; // "Stage Speed X"
    case 2138: return "StageSpeedY"; // "Stage Speed Y"
    case 2139: return "StageSpeed"; // "Stage Speed"
    case 2140: return "StageGoSpeedX"; // "Stage Go Speed X"
    case 2141: return "StageGoSpeedY"; // "Stage Go Speed Y"
    case 2142: return "StageStepDistanceX"; // "Stage Step Distance X"
    case 2143: return "StageStepDistanceY"; // "Stage Step Distance Y"
    case 2144: return "StageInitialisationPositionX"; // "Stage Initialisation Position X"
    case 2145: return "StageInitialisationPositionY"; // "Stage Initialisation Position Y"
    case 2146: return "MicroscopeMagnification";
    case 2147: return "ReflectorMagnification"; // "Reflector Magnification"
    case 2148: return "LampMirrorPosition"; // "Lamp Mirror Position"
    case 2149: return "FocusDepth";
    case 2150: return "MicroscopeType"; // "Microscope Type"
    case 2151: return "Objective Working Distance";
    case 2152: return "ReflectedLightApertureGoSpeed";
    case 2153: return "External Shutter";
    case 2154: return "ObjectiveImmersionStop"; // "Objective Immersion Stop"
    case 2155: return "Focus Start Speed";
    case 2156: return "Focus Acceleration";
    case 2157: return "ReflectedLightFieldstop"; // "Reflected Light Fieldstop"
    case 2158: return "ReflectedLightFieldstopGoSpeed";
    case 2159: return "ReflectedLightFilter 1"; // "Reflected Light Filter 1"
    case 2160: return "ReflectedLightFilter 2"; // "Reflected Light Filter 2"
    case 2161: return "ReflectedLightFilter1Position"; // "Reflected Light Filter 1 Position"
    case 2162: return "ReflectedLightFilter2Position"; // "Reflected Light Filter 2 Position"
    case 2163: return "TransmittedLightAttenuator"; // "Transmitted Light Attenuator"
    case 2164: return "ReflectedLightAttenuator"; // "Reflected Light Attenuator"
    case 2165: return "Transmitted Light Shutter";
    case 2166: return "TransmittedLightAttenuatorGoSpeed";
    case 2167: return "ReflectedLightAttenuatorGoSpeed";
    case 2176: return "TransmittedLightVirtualFilterPosition";
    case 2177: return "TransmittedLightVirtualFilter"; // "Transmitted Light Virtual Filter"
    case 2178: return "ReflectedLightVirtualFilterPosition";
    case 2179: return "ReflectedLightVirtualFilter"; // "Reflected Light Virtual Filter"
    case 2180: return "ReflectedLightHalogenLampMode"; // "Reflected Light Halogen Lamp Mode"
    case 2181: return "ReflectedLightHalogenLampVoltage"; // "Reflected Light Halogen Lamp Voltage"
    case 2182: return "ReflectedLightHalogenLampColorTemperature"; // "Reflected Light Halogen Lamp Colour Temperature" in spec
    case 2183: return "ContrastManagerMode"; // "Contrastmanager Mode"
    case 2184: return "Dazzle Protection Active";
    case 2195: return "Zoom";
    case 2196: return "ZoomGoSpeed";
    case 2197: return "LightZoom"; // "Light Zoom"
    case 2198: return "LightZoomGoSpeed";
    case 2199: return "LightZoomCoupled"; // "Lightzoom Coupled", probably "LightZoom Coupled"
    case 2200: return "TransmittedLightHalogenLampMode"; // "Transmitted Light Halogen Lamp Mode"
    case 2201: return "TransmittedLightHalogenLampVoltage"; // "Transmitted Light Halogen Lamp Voltage"
    case 2202: return "TransmittedLightHalogenLampColorTemperature"; // "Transmitted Light Halogen Colour Temperature" in spec
    case 2203: return "Reflected Coldlight Mode";
    case 2204: return "Reflected Coldlight Intensity";
    case 2205: return "Reflected Coldlight Color Temperature"; // "Reflected Coldlight Colour Temperature" in spec
    case 2206: return "Transmitted Coldlight Mode";
    case 2207: return "Transmitted Coldlight Intensity";
    case 2208: return "Transmitted Coldlight Color Temperature"; // "Transmitted Coldlight Colour Temperature" in spec
    case 2209: return "Infinityspace Portchanger Position";
    case 2210: return "Beamsplitter Infinity Space";
    case 2211: return "TwoTv VisCamChanger Position";
    case 2212: return "Beamsplitter Ocular";
    case 2213: return "TwoTv CamerasChanger Position";
    case 2214: return "Beamsplitter Cameras";
    case 2215: return "Ocular Shutter";
    case 2216: return "TwoTv CamerasChangerCube";
    case 2217: return "LightWaveLength";
    case 2218: return "Ocular Magnification";
    case 2219: return "Camera Adapter Magnification";
    case 2220: return "Microscope Port";
    case 2221: return "Ocular Total Magnification";
    case 2222: return "Field of View";
    case 2223: return "Ocular";
    case 2224: return "CameraAdapter";
    case 2225: return "StageJoystickEnabled";
    case 2226: return "ContrastManager Contrast Method"; // "ContrastManagerContrastMethod" in spec
    case 2229: return "CamerasChanger Beamsplitter Type"; // "CamerasChanger BeamSplitter Type"
    case 2235: return "Rearport Slider Position";
    case 2236: return "Rearport Source";
    case 2237: return "Beamsplitter Type Infinity Space";
    case 2238: return "Fluorescence Attenuator";
    case 2239: return "Fluorescence Attenuator Position";
    case 2247: return "tag_ID_2247";
    case 2252: return "tag_ID_2252";
    case 2253: return "tag_ID_2253";
    case 2254: return "tag_ID_2254";
    case 2255: return "tag_ID_2255";
    case 2256: return "tag_ID_2256";
    case 2257: return "tag_ID_2257";
    case 2258: return "tag_ID_2258";
    case 2259: return "tag_ID_2259";
    case 2260: return "tag_ID_2260";
    case 2261: return "Objective ID";
    case 2262: return "Reflector ID";
    case 2307: return "Camera Framestart Left"; // Camera Frame Left
    case 2308: return "Camera Framestart Top"; // Camera Frame Top
    case 2309: return "Camera Frame Width";
    case 2310: return "Camera Frame Height";
    case 2311: return "Camera Binning";
    case 2312: return "CameraFrameFull";
    case 2313: return "CameraFramePixelDistance";
    case 2318: return "DataFormatUseScaling";
    case 2319: return "CameraFrameImageOrientation";
    case 2320: return "VideoMonochromeSignalType";
    case 2321: return "VideoColorSignalType";
    case 2322: return "MeteorChannelInput";
    case 2323: return "MeteorChannelSync";
    case 2324: return "WhiteBalanceEnabled";
    case 2325: return "CameraWhiteBalanceRed";
    case 2326: return "CameraWhiteBalanceGreen";
    case 2327: return "CameraWhiteBalanceBlue";
    case 2331: return "CameraFrameScalingFactor";
    case 2562: return "Meteor Camera Type";
    case 2564: return "Exposure Time [ms]";
    case 2568: return "CameraExposureTimeAutoCalculate";
    case 2569: return "Meteor Gain Value";
    case 2571: return "Meteor Gain Automatic";
    case 2572: return "MeteorAdjustHue";
    case 2573: return "MeteorAdjustSaturation";
    case 2574: return "MeteorAdjustRedLow";
    case 2575: return "MeteorAdjustGreenLow";
    case 2576: return "Meteor Blue Low";
    case 2577: return "MeteorAdjustRedHigh";
    case 2578: return "MeteorAdjustGreenHigh";
    case 2579: return "MeteorBlue High";
    case 2582: return "CameraExposureTimeCalculationControl";
    case 2585: return "AxioCamFadingCorrectionEnable";
    case 2587: return "CameraLiveImage";
    case 2588: return "CameraLiveEnabled";
    case 2589: return "LiveImageSyncObjectName";
    case 2590: return "CameraLiveSpeed";
    case 2591: return "CameraImage";
    case 2592: return "CameraImageWidth";
    case 2593: return "CameraImageHeight";
    case 2594: return "CameraImagePixelType";
    case 2595: return "CameraImageShMemoryName";
    case 2596: return "CameraLiveImageWidth";
    case 2597: return "CameraLiveImageHeight";
    case 2598: return "CameraLiveImagePixelType";
    case 2599: return "CameraLiveImageShMemoryName";
    case 2600: return "CameraLiveMaximumSpeed";
    case 2601: return "CameraLiveBinning";
    case 2602: return "CameraLiveGainValue";
    case 2603: return "CameraLiveExposureTimeValue";
    case 2604: return "CameraLiveScalingFactor";
    case 2817: return "Image Index U";
    case 2818: return "Image Index V";
    case 2819: return "Image Index Z";
    case 2820: return "Image Channel Index"; // "Image Index C"
    case 2821: return "Image Index T";
    case 2822: return "ImageTile Index"; // "Image Index T"
    case 2823: return "Image acquisition Index";
    case 2824: return "ImageCount Tiles";
    case 2825: return "ImageCount A";
    case 2827: return "Image Index S"; // "Image Index S"
    case 2828: return "Image Index Raw";
    case 2832: return "Image Count Z";
    case 2833: return "Image Count C";
    case 2834: return "Image Count T";
    case 2838: return "Number Rows"; // "Image Count U"
    case 2839: return "Number Columns"; // "Image Count V"
    case 2840: return "Image Count S";
    case 2841: return "Original Stage Position X";
    case 2842: return "Original Stage Position Y";
    case 3088: return "LayerDrawFlags";
    case 3334: return "RemainingTime"; // "Remaining Time"
    case 3585: return "User Field 1";
    case 3586: return "User Field 2";
    case 3587: return "User Field 3";
    case 3588: return "User Field 4";
    case 3589: return "User Field 5";
    case 3590: return "User Field 6";
    case 3591: return "User Field 7";
    case 3592: return "User Field 8";
    case 3593: return "User Field 9";
    case 3594: return "User Field 10";
    case 3840: return "ID";
    case 3841: return "Name";
    case 3842: return "Value";
    case 5501: return "PvCamClockingMode";
    case 8193: return "Autofocus Status Report";
    case 8194: return "Autofocus Position";
    case 8195: return "Autofocus Position Offset";
    case 8196: return "Autofocus Empty Field Threshold";
    case 8197: return "Autofocus Calibration Name";
    case 8198: return "Autofocus Current Calibration Item";
    case 20478: return "tag_ID_20478";
    case 65537: return "CameraFrameFullWidth";
    case 65538: return "CameraFrameFullHeight";
    case 65541: return "AxioCam Shutter Signal";
    case 65542: return "AxioCam Delay Time";
    case 65543: return "AxioCam Shutter Control";
    case 65544: return "AxioCam BlackRefIsCalculated";
    case 65545: return "AxioCam Black Reference";
    case 65547: return "Camera Shading Correction";
    case 65550: return "AxioCam Enhance Color";
    case 65551: return "AxioCam NIR Mode";
    case 65552: return "CameraShutterCloseDelay";
    case 65553: return "CameraWhiteBalanceAutoCalculate";
    case 65556: return "AxioCam NIR Mode Available";
    case 65557: return "AxioCam Fading Correction Available";
    case 65559: return "AxioCam Enhance Color Available";
    case 65565: return "MeteorVideoNorm";
    case 65566: return "MeteorAdjustWhiteReference";
    case 65567: return "MeteorBlackReference";
    case 65568: return "MeteorChannelInputCountMono";
    case 65570: return "MeteorChannelInputCountRGB";
    case 65571: return "MeteorEnableVCR";
    case 65572: return "Meteor Brightness";
    case 65573: return "Meteor Contrast";
    case 65575: return "AxioCam Selector"; // "AxioCamSelector"
    case 65576: return "AxioCam Type";
    case 65577: return "AxioCam Info"; // "AxioCamInfo"
    case 65580: return "AxioCam Resolution";
    case 65581: return "AxioCam Color Model"; // "AxioCam Colour Model"
    case 65582: return "AxioCam MicroScanning";
    case 65585: return "Amplification Index";
    case 65586: return "Device Command"; // "DeviceCommand"
    case 65587: return "BeamLocation";
    case 65588: return "ComponentType";
    case 65589: return "ControllerType";
    case 65590: return "CameraWhiteBalanceCalculationRedPaint";
    case 65591: return "CameraWhiteBalanceCalculationBluePaint";
    case 65592: return "CameraWhiteBalanceSetRed";
    case 65593: return "CameraWhiteBalanceSetGreen";
    case 65594: return "CameraWhiteBalanceSetBlue";
    case 65595: return "CameraWhiteBalanceSetTargetRed";
    case 65596: return "CameraWhiteBalanceSetTargetGreen";
    case 65597: return "CameraWhiteBalanceSetTargetBlue";
    case 65598: return "ApotomeCamCalibrationMode";
    case 65599: return "ApoTome Grid Position";
    case 65600: return "ApotomeCamScannerPosition";
    case 65601: return "ApoTome Full Phase Shift";
    case 65602: return "ApoTome Grid Name";
    case 65603: return "ApoTome Staining";
    case 65604: return "ApoTome Processing Mode";
    case 65605: return "ApotomeCamLiveCombineMode";
    case 65606: return "ApoTome Filter Name";
    case 65607: return "ApoTome Filter Strength";
    case 65608: return "ApotomeCamFilterHarmonics";
    case 65609: return "ApoTome Grating Period";
    case 65610: return "ApoTome Auto Shutter Used";
    case 65611: return "Apotome Cam Status"; // "ApoTomeCamStatus"
    case 65612: return "ApotomeCamNormalize";
    case 65613: return "ApotomeCamSettingsManager";
    case 65614: return "DeepviewCamSupervisorMode";
    case 65615: return "DeepView Processing";
    case 65616: return "DeepviewCamFilterName";
    case 65617: return "DeepviewCamStatus";
    case 65618: return "DeepviewCamSettingsManager";
    case 65619: return "DeviceScalingName";
    case 65620: return "CameraShadingIsCalculated";
    case 65621: return "CameraShadingCalculationName";
    case 65622: return "CameraShadingAutoCalculate";
    case 65623: return "CameraTriggerAvailable";
    case 65626: return "CameraShutterAvailable";
    case 65627: return "AxioCam ShutterMicroScanningEnable"; // "AxioCamShutterMicroScanningEnable"
    case 65628: return "ApotomeCamLiveFocus";
    case 65629: return "DeviceInitStatus";
    case 65630: return "DeviceErrorStatus";
    case 65631: return "ApotomeCamSliderInGridPosition";
    case 65632: return "Orca NIR Mode Used";
    case 65633: return "Orca Analog Gain";
    case 65634: return "Orca Analog Offset";
    case 65635: return "Orca Binning";
    case 65636: return "Orca Bit Depth";
    case 65637: return "ApoTome Averaging Count";
    case 65638: return "DeepView DoF";
    case 65639: return "DeepView EDoF";
    case 65643: return "DeepView Slider Name";
    case 65651: return "tag_ID_65651";
    case 65652: return "tag_ID_65652";
    case 65655: return "DeepView Slider Name"; // Also "Camera NIR Mode Enabled"
    case 65657: return "tag_ID_65657";
    case 65658: return "tag_ID_65658";
    case 65661: return "tag_ID_65661";
    case 65662: return "tag_ID_65662"; // Camera driver?
    case 5439491: return "Acquisition Software";
    case 16777488: return "Excitation Wavelength";
    case 16777489: return "Emission Wavelength";
    case 101515267: return "File Name";
    case 101253123:
    case 101777411:
      return "Image Name";
    default: return "tag_ID_" + tagID;
  }
}

private String getContextSpecificKey() {
  if (context == Context.SCALING)
    return "Scale Unit for Z"; // Only within a Scalings block.
  else
    return "Title";
}
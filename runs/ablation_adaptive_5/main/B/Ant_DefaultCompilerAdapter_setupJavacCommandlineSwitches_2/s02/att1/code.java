protected Commandline setupJavacCommandlineSwitches(Commandline cmd,
                                                     boolean useDebugLevel) {
    Path classpath = getCompileClasspath();
    Path sourcepath = compileSourcepath != null ? compileSourcepath : src;
    boolean java11 = assumeJava11();

    addMemorySettings(cmd, java11);
    addGeneralCompilerSwitches(cmd);
    addClasspathSwitches(cmd, classpath, sourcepath, java11);
    addEncodingSwitch(cmd);
    addDebugSwitch(cmd, useDebugLevel, java11);
    addOptimizationSwitch(cmd);
    addDependencySwitch(cmd, java11);
    addVerboseSwitch(cmd);
    addCurrentCompilerArgs(cmd);

    return cmd;
}

private void addMemorySettings(Commandline cmd, boolean java11) {
    String prefix = java11 ? "-J-" : "-J-X";
    addMemorySetting(cmd, prefix, "ms", memoryInitialSize,
                     "memoryInitialSize");
    addMemorySetting(cmd, prefix, "mx", memoryMaximumSize,
                     "memoryMaximumSize");
}

private void addMemorySetting(Commandline cmd, String prefix,
                              String option, String value,
                              String settingName) {
    if (value == null) {
        return;
    }

    if (attributes.isForkedJavac()) {
        cmd.createArgument().setValue(prefix + option + value);
    } else {
        attributes.log("Since fork is false, ignoring "
                       + settingName + " setting.", Project.MSG_WARN);
    }
}

private void addGeneralCompilerSwitches(Commandline cmd) {
    if (attributes.getNowarn()) {
        cmd.createArgument().setValue("-nowarn");
    }

    if (deprecation) {
        cmd.createArgument().setValue("-deprecation");
    }

    if (destDir != null) {
        cmd.createArgument().setValue("-d");
        cmd.createArgument().setFile(destDir);
    }
}

private void addClasspathSwitches(Commandline cmd, Path classpath,
                                  Path sourcepath, boolean java11) {
    cmd.createArgument().setValue("-classpath");

    if (java11) {
        addJava11Classpath(cmd, classpath, sourcepath);
    } else {
        addModernClasspath(cmd, classpath, sourcepath);
    }
}

private void addJava11Classpath(Commandline cmd, Path classpath,
                                Path sourcepath) {
    Path completeClasspath = new Path(project);
    Path bootClassPath = getBootClassPath();

    if (bootClassPath.size() > 0) {
        completeClasspath.append(bootClassPath);
    }
    if (extdirs != null) {
        completeClasspath.addExtdirs(extdirs);
    }

    completeClasspath.append(classpath);
    completeClasspath.append(sourcepath);
    cmd.createArgument().setPath(completeClasspath);
}

private void addModernClasspath(Commandline cmd, Path classpath,
                                Path sourcepath) {
    cmd.createArgument().setPath(classpath);

    if (sourcepath.size() > 0) {
        addPathOption(cmd, "-sourcepath", sourcepath);
    }

    if (target != null) {
        addValueOption(cmd, "-target", target);
    }

    Path bootClassPath = getBootClassPath();
    if (bootClassPath.size() > 0) {
        addPathOption(cmd, "-bootclasspath", bootClassPath);
    }

    if (extdirs != null && extdirs.size() > 0) {
        addPathOption(cmd, "-extdirs", extdirs);
    }
}

private void addEncodingSwitch(Commandline cmd) {
    if (encoding != null) {
        addValueOption(cmd, "-encoding", encoding);
    }
}

private void addDebugSwitch(Commandline cmd, boolean useDebugLevel,
                            boolean java11) {
    if (!debug) {
        String noDebugArgument = getNoDebugArgument();
        if (noDebugArgument != null) {
            cmd.createArgument().setValue(noDebugArgument);
        }
        return;
    }

    if (useDebugLevel && !java11) {
        String debugLevel = attributes.getDebugLevel();
        cmd.createArgument().setValue(debugLevel == null
                                      ? "-g" : "-g:" + debugLevel);
    } else {
        cmd.createArgument().setValue("-g");
    }
}

private void addOptimizationSwitch(Commandline cmd) {
    if (optimize) {
        cmd.createArgument().setValue("-O");
    }
}

private void addDependencySwitch(Commandline cmd, boolean java11) {
    if (!depend) {
        return;
    }

    if (java11) {
        cmd.createArgument().setValue("-depend");
    } else if (assumeJava12()) {
        cmd.createArgument().setValue("-Xdepend");
    } else {
        attributes.log("depend attribute is not supported by the "
                       + "modern compiler", Project.MSG_WARN);
    }
}

private void addVerboseSwitch(Commandline cmd) {
    if (verbose) {
        cmd.createArgument().setValue("-verbose");
    }
}

private void addValueOption(Commandline cmd, String option, String value) {
    cmd.createArgument().setValue(option);
    cmd.createArgument().setValue(value);
}

private void addPathOption(Commandline cmd, String option, Path value) {
    cmd.createArgument().setValue(option);
    cmd.createArgument().setPath(value);
}
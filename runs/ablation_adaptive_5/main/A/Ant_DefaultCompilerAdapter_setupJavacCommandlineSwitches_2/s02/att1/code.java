protected Commandline setupJavacCommandlineSwitches(Commandline cmd,
                                                     boolean useDebugLevel) {
    Path classpath = getCompileClasspath();
    Path sourcepath = compileSourcepath != null ? compileSourcepath : src;
    boolean java11 = assumeJava11();

    addMemoryArgument(cmd, "memoryInitialSize", "ms", memoryInitialSize, java11);
    addMemoryArgument(cmd, "memoryMaximumSize", "mx", memoryMaximumSize, java11);

    addFlag(cmd, attributes.getNowarn(), "-nowarn");
    addFlag(cmd, deprecation, "-deprecation");

    if (destDir != null) {
        addArgument(cmd, "-d");
        cmd.createArgument().setFile(destDir);
    }

    addArgument(cmd, "-classpath");
    if (java11) {
        addJava11Classpath(cmd, classpath, sourcepath);
    } else {
        addModernClasspathOptions(cmd, classpath, sourcepath);
    }

    addOption(cmd, "-encoding", encoding);
    addDebugOptions(cmd, useDebugLevel, java11);

    addFlag(cmd, optimize, "-O");
    addDependOptions(cmd, java11);
    addFlag(cmd, verbose, "-verbose");

    addCurrentCompilerArgs(cmd);
    return cmd;
}

private void addMemoryArgument(Commandline cmd,
                               String settingName,
                               String option,
                               String value,
                               boolean java11) {
    if (value == null) {
        return;
    }

    if (!attributes.isForkedJavac()) {
        attributes.log("Since fork is false, ignoring "
                       + settingName + " setting.", Project.MSG_WARN);
        return;
    }

    String prefix = java11 ? "-J-" : "-J-X";
    addArgument(cmd, prefix + option + value);
}

private void addJava11Classpath(Commandline cmd,
                                Path classpath,
                                Path sourcepath) {
    Path combinedClasspath = new Path(project);
    Path bootClasspath = getBootClassPath();

    if (bootClasspath.size() > 0) {
        combinedClasspath.append(bootClasspath);
    }
    if (extdirs != null) {
        combinedClasspath.addExtdirs(extdirs);
    }

    combinedClasspath.append(classpath);
    combinedClasspath.append(sourcepath);
    cmd.createArgument().setPath(combinedClasspath);
}

private void addModernClasspathOptions(Commandline cmd,
                                       Path classpath,
                                       Path sourcepath) {
    cmd.createArgument().setPath(classpath);

    if (sourcepath.size() > 0) {
        addPathOption(cmd, "-sourcepath", sourcepath);
    }

    addOption(cmd, "-target", target);

    Path bootClasspath = getBootClassPath();
    if (bootClasspath.size() > 0) {
        addPathOption(cmd, "-bootclasspath", bootClasspath);
    }

    if (extdirs != null && extdirs.size() > 0) {
        addPathOption(cmd, "-extdirs", extdirs);
    }
}

private void addDebugOptions(Commandline cmd,
                             boolean useDebugLevel,
                             boolean java11) {
    if (!debug) {
        String noDebugArgument = getNoDebugArgument();
        if (noDebugArgument != null) {
            addArgument(cmd, noDebugArgument);
        }
        return;
    }

    if (useDebugLevel && !java11) {
        String debugLevel = attributes.getDebugLevel();
        addArgument(cmd, debugLevel == null ? "-g" : "-g:" + debugLevel);
        return;
    }

    addArgument(cmd, "-g");
}

private void addDependOptions(Commandline cmd, boolean java11) {
    if (!depend) {
        return;
    }

    if (java11) {
        addArgument(cmd, "-depend");
    } else if (assumeJava12()) {
        addArgument(cmd, "-Xdepend");
    } else {
        attributes.log("depend attribute is not supported by the modern compiler",
                       Project.MSG_WARN);
    }
}

private void addFlag(Commandline cmd, boolean enabled, String flag) {
    if (enabled) {
        addArgument(cmd, flag);
    }
}

private void addOption(Commandline cmd, String option, String value) {
    if (value != null) {
        addArgument(cmd, option);
        addArgument(cmd, value);
    }
}

private void addPathOption(Commandline cmd, String option, Path path) {
    addArgument(cmd, option);
    cmd.createArgument().setPath(path);
}

private void addArgument(Commandline cmd, String value) {
    cmd.createArgument().setValue(value);
}
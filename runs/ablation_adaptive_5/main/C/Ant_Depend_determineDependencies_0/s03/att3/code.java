private static final class DependencyCacheState {
    private Hashtable dependencies = new Hashtable();
    private boolean fileExists;
    private long lastModified = Long.MAX_VALUE;
    private boolean dirty;
}

private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    DependencyCacheState cacheState = loadDependencyCache();
    collectDependencies(cacheState);
    determineClasspathDependencies(cacheState.dependencies);

    if (cache != null && cacheState.dirty) {
        writeCachedDependencies(cacheState.dependencies);
    }
}

private DependencyCacheState loadDependencyCache() throws IOException {
    DependencyCacheState cacheState = new DependencyCacheState();

    if (cache == null) {
        return cacheState;
    }

    File cacheFile = new File(cache, CACHE_FILE_NAME);
    cacheState.fileExists = cacheFile.exists();
    cacheState.lastModified = cacheFile.lastModified();

    if (cacheState.fileExists) {
        cacheState.dependencies = readCachedDependencies(cacheFile);
    }

    return cacheState;
}

private void collectDependencies(DependencyCacheState cacheState)
    throws IOException {

    Enumeration classFiles = getClassFiles(destPath).elements();
    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        addClassFileInfo(info);

        Vector dependencies = getCachedDependencies(info, cacheState);
        if (dependencies == null) {
            dependencies = analyzeDependencies(info);
            cacheState.dependencies.put(info.className, dependencies);
            cacheState.dirty = true;
        }

        addAffectedClasses(info, dependencies);
    }
}

private void addClassFileInfo(ClassFileInfo info) {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);
}

private Vector getCachedDependencies(ClassFileInfo info,
                                     DependencyCacheState cacheState) {
    if (cache == null
        || !cacheState.fileExists
        || cacheState.lastModified <= info.absoluteFile.lastModified()) {
        return null;
    }

    return (Vector) cacheState.dependencies.get(info.className);
}

private Vector analyzeDependencies(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector dependencies = new Vector();
    Enumeration dependencyEnumeration = analyzer.getClassDependencies();
    while (dependencyEnumeration.hasMoreElements()) {
        Object dependency = dependencyEnumeration.nextElement();
        dependencies.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }

    return dependencies;
}

private void addAffectedClasses(ClassFileInfo info, Vector dependencies) {
    Enumeration dependencyEnumeration = dependencies.elements();
    while (dependencyEnumeration.hasMoreElements()) {
        String dependency = (String) dependencyEnumeration.nextElement();
        Hashtable affectedClasses =
            (Hashtable) affectedClassMap.get(dependency);

        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependency, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependency + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable dependencyMap)
    throws IOException {

    classpathDependencies = null;
    Path checkPath = getCheckClassPath();

    if (checkPath == null) {
        log("No classpath to check", Project.MSG_DEBUG);
        return;
    }

    classpathDependencies = new Hashtable();
    AntClassLoader loader = null;

    try {
        loader = getProject().createClassLoader(checkPath);
        collectClasspathDependencies(dependencyMap, loader);
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void collectClasspathDependencies(Hashtable dependencyMap,
                                          AntClassLoader loader)
    throws IOException {

    Hashtable classpathFileCache = new Hashtable();
    Object nullFileMarker = new Object();
    Enumeration classNames = dependencyMap.keys();

    while (classNames.hasMoreElements()) {
        String className = (String) classNames.nextElement();
        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);

        Vector dependencies = (Vector) dependencyMap.get(className);
        Hashtable classFiles = new Hashtable();
        classpathDependencies.put(className, classFiles);

        addClasspathDependencies(className, dependencies, classFiles,
                                 classpathFileCache, nullFileMarker, loader);
    }
}

private void addClasspathDependencies(String className,
                                      Vector dependencies,
                                      Hashtable classFiles,
                                      Hashtable classpathFileCache,
                                      Object nullFileMarker,
                                      AntClassLoader loader)
    throws IOException {

    Enumeration dependencyEnumeration = dependencies.elements();
    while (dependencyEnumeration.hasMoreElements()) {
        String dependency = (String) dependencyEnumeration.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);

        Object classpathFile = classpathFileCache.get(dependency);
        if (classpathFile == null) {
            classpathFile = findClasspathFile(className, dependency,
                                              nullFileMarker, loader);
            classpathFileCache.put(dependency, classpathFile);
        }

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log("Adding a classpath dependency on " + file,
                Project.MSG_DEBUG);
            classFiles.put(file, file);
        }
    }
}

private Object findClasspathFile(String className,
                                 String dependency,
                                 Object nullFileMarker,
                                 AntClassLoader loader)
    throws IOException {

    if (isBaseClassLibraryDependency(dependency)) {
        log("Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG);
        return nullFileMarker;
    }

    URL classUrl =
        loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classUrl, Project.MSG_DEBUG);

    Object classpathFile = nullFileMarker;
    if (classUrl != null) {
        classpathFile = getClasspathFile(classUrl, nullFileMarker);
        log("Class " + className + " depends on " + classpathFile
            + " due to " + dependency, Project.MSG_DEBUG);
    }

    return classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private Object getClasspathFile(URL classUrl, Object nullFileMarker)
    throws IOException {

    if ("jar".equals(classUrl.getProtocol())) {
        return getJarFile(classUrl);
    }

    if ("file".equals(classUrl.getProtocol())) {
        return new File(FileUtils.getFileUtils().fromURI(
            classUrl.toExternalForm()));
    }

    return nullFileMarker;
}

private File getJarFile(URL classUrl) throws IOException {
    String jarFilePath = classUrl.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);

    if (!jarFilePath.startsWith("file:")) {
        throw new IOException("Bizarre nested path in jar: protocol: "
                              + jarFilePath);
    }

    return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
}
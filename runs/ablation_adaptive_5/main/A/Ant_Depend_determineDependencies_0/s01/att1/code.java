private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    DependencyCache dependencyCache = loadDependencyCache();
    boolean cacheDirty = processClassFiles(dependencyCache);

    determineClasspathDependencies(dependencyCache.dependencies);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyCache.dependencies);
    }
}

private DependencyCache loadDependencyCache() throws IOException {
    Hashtable dependencies = new Hashtable();

    if (cache == null) {
        return new DependencyCache(dependencies, false, Long.MAX_VALUE);
    }

    File cacheFile = new File(cache, CACHE_FILE_NAME);
    boolean exists = cacheFile.exists();

    if (exists) {
        dependencies = readCachedDependencies(cacheFile);
    }

    return new DependencyCache(
        dependencies,
        exists,
        cacheFile.lastModified()
    );
}

private boolean processClassFiles(DependencyCache dependencyCache)
    throws IOException {

    boolean cacheDirty = false;
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        registerClassFile(info);

        Vector dependencies = getCachedDependencies(info, dependencyCache);
        if (dependencies == null) {
            dependencies = analyzeDependencies(info);
            dependencyCache.dependencies.put(info.className, dependencies);
            cacheDirty = true;
        }

        registerAffectedClasses(info, dependencies);
    }

    return cacheDirty;
}

private void registerClassFile(ClassFileInfo info) {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);
}

private Vector getCachedDependencies(
    ClassFileInfo info,
    DependencyCache dependencyCache) {

    if (cache == null
        || !dependencyCache.exists
        || dependencyCache.lastModified <= info.absoluteFile.lastModified()) {
        return null;
    }

    return (Vector) dependencyCache.dependencies.get(info.className);
}

private Vector analyzeDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector dependencies = new Vector();
    Enumeration analyzedDependencies = analyzer.getClassDependencies();

    while (analyzedDependencies.hasMoreElements()) {
        Object dependency = analyzedDependencies.nextElement();
        dependencies.addElement(dependency);
        log(
            "Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG
        );
    }

    return dependencies;
}

private void registerAffectedClasses(
    ClassFileInfo info,
    Vector dependencies) {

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
        log(
            dependency + " affects " + info.className,
            Project.MSG_DEBUG
        );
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
        populateClasspathDependencies(loader, dependencyMap);
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void populateClasspathDependencies(
    AntClassLoader loader,
    Hashtable dependencyMap) throws IOException {

    Hashtable classpathFileCache = new Hashtable();
    Object nullFileMarker = new Object();
    Enumeration classNames = dependencyMap.keys();

    while (classNames.hasMoreElements()) {
        String className = (String) classNames.nextElement();
        log(
            "Determining classpath dependencies for " + className,
            Project.MSG_DEBUG
        );

        Vector dependencies = (Vector) dependencyMap.get(className);
        Hashtable classFiles = new Hashtable();
        classpathDependencies.put(className, classFiles);

        addClasspathDependencies(
            loader,
            className,
            dependencies,
            classFiles,
            classpathFileCache,
            nullFileMarker
        );
    }
}

private void addClasspathDependencies(
    AntClassLoader loader,
    String className,
    Vector dependencies,
    Hashtable classFiles,
    Hashtable classpathFileCache,
    Object nullFileMarker) throws IOException {

    Enumeration dependencyEnumeration = dependencies.elements();

    while (dependencyEnumeration.hasMoreElements()) {
        String dependency =
            (String) dependencyEnumeration.nextElement();

        Object classpathFile = findClasspathFile(
            loader,
            className,
            dependency,
            classpathFileCache,
            nullFileMarker
        );

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log(
                "Adding a classpath dependency on " + file,
                Project.MSG_DEBUG
            );
            classFiles.put(file, file);
        }
    }
}

private Object findClasspathFile(
    AntClassLoader loader,
    String className,
    String dependency,
    Hashtable classpathFileCache,
    Object nullFileMarker) throws IOException {

    log("Looking for " + dependency, Project.MSG_DEBUG);

    Object cachedFile = classpathFileCache.get(dependency);
    if (cachedFile != null) {
        return cachedFile;
    }

    Object classpathFile = nullFileMarker;

    if (isBaseClassLibraryDependency(dependency)) {
        log(
            "Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG
        );
    } else {
        URL classUrl = loader.getResource(
            dependency.replace('.', '/') + ".class"
        );
        log("URL is " + classUrl, Project.MSG_DEBUG);

        if (classUrl != null) {
            File resolvedFile = resolveClasspathFile(classUrl);
            if (resolvedFile != null) {
                classpathFile = resolvedFile;
            }

            log(
                "Class " + className + " depends on " + classpathFile
                    + " due to " + dependency,
                Project.MSG_DEBUG
            );
        }
    }

    classpathFileCache.put(dependency, classpathFile);
    return classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private File resolveClasspathFile(URL classUrl) throws IOException {
    if ("jar".equals(classUrl.getProtocol())) {
        return resolveJarFile(classUrl);
    }

    if ("file".equals(classUrl.getProtocol())) {
        return new File(
            FileUtils.getFileUtils().fromURI(classUrl.toExternalForm())
        );
    }

    return null;
}

private File resolveJarFile(URL classUrl) throws IOException {
    String jarFilePath = classUrl.getFile();
    int classMarker = jarFilePath.indexOf('!');

    if (classMarker < 0) {
        throw new IOException("Invalid jar URL: " + classUrl);
    }

    jarFilePath = jarFilePath.substring(0, classMarker);
    if (!jarFilePath.startsWith("file:")) {
        throw new IOException(
            "Bizarre nested path in jar: protocol: " + jarFilePath
        );
    }

    return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
}

private static final class DependencyCache {
    private final Hashtable dependencies;
    private final boolean exists;
    private final long lastModified;

    private DependencyCache(
        Hashtable dependencies,
        boolean exists,
        long lastModified) {

        this.dependencies = dependencies;
        this.exists = exists;
        this.lastModified = lastModified;
    }
}
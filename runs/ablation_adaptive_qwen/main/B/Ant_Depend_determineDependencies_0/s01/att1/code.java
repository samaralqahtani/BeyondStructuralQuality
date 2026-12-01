private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    
    Hashtable dependencyMap = loadDependencyCache();
    
    processClassFiles(dependencyMap);
    
    determineClasspathDependencies(dependencyMap);
    
    saveDependencyCacheIfNeeded(dependencyMap);
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private Hashtable loadDependencyCache() throws IOException {
    Hashtable dependencyMap = new Hashtable();
    
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    
    return dependencyMap;
}

private void processClassFiles(Hashtable dependencyMap) throws IOException {
    Vector classFiles = getClassFiles(destPath);
    for (Enumeration classfileEnum = classFiles.elements(); classfileEnum.hasMoreElements();) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        processSingleClassFile(info, dependencyMap);
    }
}

private void processSingleClassFile(ClassFileInfo info, Hashtable dependencyMap) throws IOException {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);

    Vector dependencyList = getCachedOrAnalyzedDependencies(info, dependencyMap);
    
    updateAffectedClasses(info, dependencyList);
}

private Vector getCachedOrAnalyzedDependencies(ClassFileInfo info, Hashtable dependencyMap) throws IOException {
    Vector dependencyList = tryGetCachedDependencies(info, dependencyMap);
    
    if (dependencyList == null) {
        dependencyList = analyzeClassDependencies(info);
        dependencyMap.put(info.className, dependencyList);
    }
    
    return dependencyList;
}

private Vector tryGetCachedDependencies(ClassFileInfo info, Hashtable dependencyMap) {
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists() && cacheFile.lastModified() > info.absoluteFile.lastModified()) {
            return (Vector) dependencyMap.get(info.className);
        }
    }
    return null;
}

private Vector analyzeClassDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    
    Vector dependencyList = new Vector();
    for (Enumeration depEnum = analyzer.getClassDependencies(); depEnum.hasMoreElements();) {
        Object dependency = depEnum.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    
    return dependencyList;
}

private void updateAffectedClasses(ClassFileInfo info, Vector dependencyList) {
    for (Enumeration depEnum = dependencyList.elements(); depEnum.hasMoreElements();) {
        String dependentClass = (String) depEnum.nextElement();
        updateAffectedClassMapping(info, dependentClass);
    }
}

private void updateAffectedClassMapping(ClassFileInfo info, String dependentClass) {
    Hashtable affectedClasses = (Hashtable) affectedClassMap.get(dependentClass);
    if (affectedClasses == null) {
        affectedClasses = new Hashtable();
        affectedClassMap.put(dependentClass, affectedClasses);
    }
    
    affectedClasses.put(info.className, info);
    log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
}

private void determineClasspathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    
    if (checkPath != null) {
        classpathDependencies = processClasspathDependencies(checkPath, dependencyMap);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private Hashtable processClasspathDependencies(Path checkPath, Hashtable dependencyMap) throws IOException {
    Hashtable classpathDeps = new Hashtable();
    AntClassLoader loader = null;
    
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable classpathFileCache = new Hashtable();
        Object nullFileMarker = new Object();
        
        for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
            String className = (String) e.nextElement();
            processClasspathForClass(className, dependencyMap, classpathDeps, 
                                    loader, classpathFileCache, nullFileMarker);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
    
    return classpathDeps;
}

private void processClasspathForClass(String className, Hashtable dependencyMap, 
                                     Hashtable classpathDeps, AntClassLoader loader,
                                     Hashtable classpathFileCache, Object nullFileMarker) throws IOException {
    log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
    Vector dependencyList = (Vector) dependencyMap.get(className);
    Hashtable dependencies = new Hashtable();
    classpathDeps.put(className, dependencies);
    
    for (Enumeration e2 = dependencyList.elements(); e2.hasMoreElements();) {
        String dependency = (String) e2.nextElement();
        processSingleClasspathDependency(dependency, className, dependencies, 
                                       loader, classpathFileCache, nullFileMarker);
    }
}

private void processSingleClasspathDependency(String dependency, String className,
                                             Hashtable dependencies, AntClassLoader loader,
                                             Hashtable classpathFileCache, Object nullFileMarker) throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);
    Object classpathFileObject = classpathFileCache.get(dependency);
    
    if (classpathFileObject == null) {
        classpathFileObject = processNewClasspathDependency(dependency, loader);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    
    if (classpathFileObject != nullFileMarker) {
        File jarFile = (File) classpathFileObject;
        log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
        dependencies.put(jarFile, jarFile);
    }
}

private Object processNewClasspathDependency(String dependency, AntClassLoader loader) throws IOException {
    Object nullFileMarker = new Object();
    Object classpathFileObject = nullFileMarker;
    
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        
        if (classURL != null) {
            classpathFileObject = getFileFromURL(classURL);
            log("Class depends on " + classpathFileObject + " due to " + dependency, Project.MSG_DEBUG);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    
    return classpathFileObject;
}

private Object getFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        
        if (jarFilePath.startsWith("file:")) {
            return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    
    return new Object(); // fallback
}

private void saveDependencyCacheIfNeeded(Hashtable dependencyMap) throws IOException {
    if (cache != null) {
        writeCachedDependencies(dependencyMap);
    }
}
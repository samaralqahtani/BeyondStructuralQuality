public void printElementDecl(PrintWriter out, Project p, String name, Class<?> element) {
    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    StringBuilder sb = new StringBuilder();
    buildElementDeclaration(sb, name, element, ih);
    out.println(sb);

    sb = new StringBuilder();
    buildAttributeList(sb, name, ih);
    out.println(sb);

    processNestedElements(out, p, ih, name);
}

private IntrospectionHelper getIntrospectionHelper(Project p, Class<?> element) {
    try {
        return IntrospectionHelper.getHelper(p, element);
    } catch (Throwable t) {
        return null;
    }
}

private void buildElementDeclaration(StringBuilder sb, String name, Class<?> element, IntrospectionHelper ih) {
    sb.append("<!ELEMENT ").append(name).append(" ");

    if (org.apache.tools.ant.types.Reference.class.equals(element)) {
        sb.append("EMPTY>").append(LINE_SEP);
        sb.append("<!ATTLIST ").append(name)
          .append(LINE_SEP).append("          id ID #IMPLIED")
          .append(LINE_SEP).append("          refid IDREF #IMPLIED")
          .append(">").append(LINE_SEP);
        return;
    }

    Vector<String> nestedElements = getNestedElements(ih, element);
    if (nestedElements.isEmpty()) {
        sb.append("EMPTY");
    } else {
        sb.append("(").append(String.join(" | ", nestedElements)).append(")");
        if (nestedElements.size() > 1 || !nestedElements.get(0).equals("#PCDATA")) {
            sb.append("*");
        }
    }
    sb.append(">");
}

private Vector<String> getNestedElements(IntrospectionHelper ih, Class<?> element) {
    Vector<String> nestedElements = new Vector<>();
    if (ih.supportsCharacters()) {
        nestedElements.add("#PCDATA");
    }
    if (TaskContainer.class.isAssignableFrom(element)) {
        nestedElements.add(TASKS);
    }
    Enumeration<?> e = ih.getNestedElements();
    while (e.hasMoreElements()) {
        nestedElements.add((String) e.nextElement());
    }
    return nestedElements;
}

private void buildAttributeList(StringBuilder sb, String name, IntrospectionHelper ih) {
    sb.append("<!ATTLIST ").append(name)
      .append(LINE_SEP).append("          id ID #IMPLIED");

    Enumeration<String> attributes = ih.getAttributes();
    while (attributes.hasMoreElements()) {
        String attrName = attributes.nextElement();
        if ("id".equals(attrName)) {
            continue;
        }
        sb.append(LINE_SEP).append("          ").append(attrName).append(" ");
        sb.append(getAttributeType(ih, attrName)).append("#IMPLIED");
    }
    sb.append(">").append(LINE_SEP);
}

private String getAttributeType(IntrospectionHelper ih, String attrName) {
    Class<?> type = ih.getAttributeType(attrName);

    if (type.equals(Boolean.class) || type.equals(Boolean.TYPE)) {
        return BOOLEAN + " ";
    } else if (Reference.class.isAssignableFrom(type)) {
        return "IDREF ";
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        return getEnumeratedAttributeValues(type);
    } else if (isEnumType(type)) {
        return getEnumValues(type);
    } else {
        return "CDATA ";
    }
}

private boolean isEnumType(Class<?> type) {
    return type.getSuperclass() != null && type.getSuperclass().getName().equals("java.lang.Enum");
}

private String getEnumeratedAttributeValues(Class<?> type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            return "CDATA ";
        }
        return "(" + String.join(" | ", values) + ") ";
    } catch (InstantiationException | IllegalAccessException e) {
        return "CDATA ";
    }
}

private String getEnumValues(Class<?> type) {
    try {
        Object[] values = (Object[]) type.getMethod("values").invoke(null);
        if (values.length == 0) {
            return "CDATA ";
        }
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(" | ");
            }
            sb.append(type.getMethod("name").invoke(values[i]));
        }
        sb.append(") ");
        return sb.toString();
    } catch (Exception e) {
        return "CDATA ";
    }
}

private void processNestedElements(PrintWriter out, Project p, IntrospectionHelper ih, String name) {
    Vector<String> nestedElements = getNestedElements(ih, ih.getElementType(name));
    for (String nestedName : nestedElements) {
        if (!"#PCDATA".equals(nestedName) && !TASKS.equals(nestedName) && !TYPES.equals(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}
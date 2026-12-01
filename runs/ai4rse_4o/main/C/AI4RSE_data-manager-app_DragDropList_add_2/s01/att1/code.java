public void add(int index, T item) {
    validateInput(index, item);

    DragDropItem<T> constructedItem = createDragDropItem(item);
    addItemToList(index, constructedItem);
    setupDragDropListeners(constructedItem);

    updateDraggable();
}

private void validateInput(int index, T item) {
    Objects.requireNonNull(item, "Item cannot be null");
    if (index < 0 || index > items.size()) {
        throw new IndexOutOfBoundsException("Index out of bounds");
    }
    if (index != 0 && index != items.size() && getAt(index) == item) {
        throw new IllegalArgumentException("Item already exists at the specified index");
    }
}

private DragDropItem<T> createDragDropItem(T item) {
    return new DragDropItem<>(item);
}

private void addItemToList(int index, DragDropItem<T> constructedItem) {
    if (index == 0) {
        addItemAsFirst(constructedItem);
    } else if (index == items.size()) {
        addItemAsLast(constructedItem);
    } else {
        addItemAtIndex(index, constructedItem);
    }
}

private void addItemAsFirst(DragDropItem<T> constructedItem) {
    items.addFirst(constructedItem);
    getContent().addComponentAsFirst(constructedItem);
}

private void addItemAsLast(DragDropItem<T> constructedItem) {
    items.add(constructedItem);
    getContent().add(constructedItem);
    constructedItem.setDropAfterEnabled(true);
}

private void addItemAtIndex(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void setupDragDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> handleDropEvent(dropEvent, false));
    constructedItem.addDropAfterListener(dropEvent -> handleDropEvent(dropEvent, true));
    constructedItem.addDragStartListener(this::handleDragStartEvent);
    constructedItem.addDragEndListener(this::handleDragEndEvent);
}

private void handleDropEvent(DragDropEvent dropEvent, boolean isAfter) {
    if (dropEvent.getDragSourceComponent().isEmpty()) {
        return;
    }
    dropEvent.getDragSourceComponent().ifPresent(source -> {
        if (source instanceof DragDropItem<?> sourceDragDropItem
                && dropEvent.getComponent() instanceof DragDropItem<?> targetDragDropItem
                && itemClazz.equals(targetDragDropItem.getItem().getClass())
                && itemClazz.equals(sourceDragDropItem.getItem().getClass())) {
            int dropPosition = items.indexOf(targetDragDropItem);
            move(isAfter ? dropPosition + 1 : dropPosition, (DragDropItem<T>) sourceDragDropItem);
        }
    });
}

private void handleDragStartEvent(DragStartEvent dragStartEvent) {
    items.forEach(it -> it.setDropActive(true));
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    disableDropTargetsAroundDraggedItem(draggedIdx);
    dragStartEvent.getComponent().setDropActive(false);
    dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
}

private void disableDropTargetsAroundDraggedItem(int draggedIdx) {
    if (draggedIdx > 0) {
        items.get(draggedIdx - 1).setDropAfterEnabled(false);
    }
    if (draggedIdx < items.size() - 1) {
        items.get(draggedIdx + 1).setDropBeforeEnabled(false);
    }
}

private void handleDragEndEvent(DragEndEvent dragEndEvent) {
    items.forEach(it -> it.setDropActive(false));
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}
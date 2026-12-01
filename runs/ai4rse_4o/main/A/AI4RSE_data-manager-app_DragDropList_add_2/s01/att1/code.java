public void add(int index, T item) {
    validateInput(index, item);

    DragDropItem<T> constructedItem = new DragDropItem<>(item);
    addItemToList(index, constructedItem);
    updateDraggable();

    configureDropListeners(constructedItem);
    configureDragListeners(constructedItem);
}

private void validateInput(int index, T item) {
    Objects.requireNonNull(item, "Item cannot be null");
    if (index < 0 || index > items.size()) {
        throw new IndexOutOfBoundsException("Index out of bounds");
    }
    if (index != 0 && index != items.size() && getAt(index) == item) {
        return;
    }
}

private void addItemToList(int index, DragDropItem<T> constructedItem) {
    if (index == 0) {
        items.addFirst(constructedItem);
        getContent().addComponentAsFirst(constructedItem);
    } else if (index == items.size()) {
        items.add(constructedItem);
        getContent().add(constructedItem);
        constructedItem.setDropAfterEnabled(true);
    } else {
        DragDropItem<T> currentItemAtTheIndex = items.get(index);
        int componentIndex = getContent().indexOf(currentItemAtTheIndex);
        items.add(index, constructedItem);
        getContent().addComponentAtIndex(componentIndex, constructedItem);
    }
}

private void configureDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> handleDropEvent(dropEvent, false));
    constructedItem.addDropAfterListener(dropEvent -> handleDropEvent(dropEvent, true));
}

private void handleDropEvent(DropEvent dropEvent, boolean isAfter) {
    if (dropEvent.getDragSourceComponent().isEmpty()) {
        return;
    }
    if (isValidDropEvent(dropEvent)) {
        DragDropItem<?> sourceDragDropItem = (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
        DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
        int dropPosition = items.indexOf(targetDragDropItem);
        move(isAfter ? dropPosition + 1 : dropPosition, (DragDropItem<T>) sourceDragDropItem);
    }
}

private boolean isValidDropEvent(DropEvent dropEvent) {
    return dropEvent.getDragSourceComponent().orElseThrow() instanceof DragDropItem<?> sourceDragDropItem
            && dropEvent.getComponent() instanceof DragDropItem<?> targetDragDropItem
            && itemClazz.equals(targetDragDropItem.getItem().getClass())
            && itemClazz.equals(sourceDragDropItem.getItem().getClass());
}

private void configureDragListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(this::handleDragStart);
    constructedItem.addDragEndListener(this::handleDragEnd);
}

private void handleDragStart(DragStartEvent dragStartEvent) {
    items.forEach(it -> it.setDropActive(true));
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    if (draggedIdx > 0) {
        items.get(draggedIdx - 1).setDropAfterEnabled(false);
    }
    if (draggedIdx < items.size() - 1) {
        items.get(draggedIdx + 1).setDropBeforeEnabled(false);
    }
    DragDropItem<T> draggedItem = dragStartEvent.getComponent();
    draggedItem.setDropActive(false);
    draggedItem.setClassName(INVISIBLE_CSS, true);
}

private void handleDragEnd(DragEndEvent dragEndEvent) {
    items.forEach(it -> it.setDropActive(false));
    DragDropItem<T> draggedItem = dragEndEvent.getComponent();
    draggedItem.setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}
private static final KeyMapping.Category CATEGORY =
        KeyMapping.Category.register(
                ResourceLocation.fromNamespaceAndPath("dupehunter", "main")
        );
private static KeyMapping bind(String name, int key) {
    return KeyBindingHelper.registerKeyBinding(new KeyMapping(
            name, InputConstants.Type.KEYSYM, key, CATEGORY));
}

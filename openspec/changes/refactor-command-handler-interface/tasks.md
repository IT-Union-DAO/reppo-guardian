## 1. Design and Architecture

- [x] 1.1 Create design document outlining the common interface extraction
- [x] 1.2 Define the new CommandHandler interface with hasPermission method
- [x] 1.3 Plan integration of PermissionEvaluator into command chains

## 2. Implementation

- [x] 2.1 Create CommandHandler interface with common methods
- [x] 2.2 Refactor SlashCommandHandler to extend CommandHandler
- [x] 2.3 Refactor MessageCommandHandler to extend CommandHandler
- [x] 2.4 Create MessageCommandChain similar to SlashCommandChain
- [x] 2.5 Modify SlashCommandChain to check permissions before processing
- [x] 2.6 Implement permission checking in both command chains
- [x] 2.7 Update all existing command handler implementations to implement hasPermission

## 3. Cleanup

- [ ] 3.1 Remove references to removed command handlers from codebase
- [ ] 3.2 Update any documentation or comments referencing removed handlers

## 5. Documentation

- [ ] 5.1 Update specification documents for modified capabilities
- [ ] 5.2 Document the new permission checking mechanism
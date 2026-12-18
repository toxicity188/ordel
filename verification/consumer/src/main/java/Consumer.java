/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

import io.github.toxicity188.ordel.*;
import io.github.toxicity188.ordel.sender.SenderAdapter;
import net.kyori.adventure.audience.Audience;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import java.util.Locale;
class Consumer {
 public static void main(String[] args) throws Exception {
  var manager = new CommandManager<String>(ExecutionCoordinator.simpleCoordinator(), CommandRegistrationHandler.nullCommandRegistrationHandler()) {
   public boolean hasPermission(String sender, String permission) { return true; }
  };
  var engine = Ordel.builder(manager).senderAdapter(new SenderAdapter<String>() {
   public Audience audience(String sender) { return Audience.empty(); }
   public Locale locale(String sender) { return Locale.KOREA; }
   public boolean isPlayer(String sender) { return false; }
  }).build();
  engine.command("sample").autoHelp().register(root -> root.command("status").build(b -> b.handler(c -> engine.messages().info(c.sender(), "errors.execution"))));
  manager.commandExecutor().executeCommand("console", "sample status").join();
  if(engine.help().render("console","sample",1).lines().size()!=3) throw new AssertionError();
 }
}

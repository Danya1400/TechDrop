import { initializeApp } from "firebase-admin/app";
import { FieldValue, getFirestore, type DocumentData, type Transaction } from "firebase-admin/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";

initializeApp();
const db = getFirestore();
const region = "us-central1";

type PhoneCounts = Record<string, number>;

const upgradeOnlyPhoneIds = new Set([
  "redminote10promaxarchive", "redminote9promaxarchive", "redmik20proarchive",
  "redmik30proarchive", "redmik40gamingarchive", "redmik50gamingarchive",
  "redmik60proarchive", "pocof1archive", "pocox3proarchive", "pocof2proarchive",
  "pocof4gtarchive", "xiaomimi10tproarchive", "xiaomi11tproarchive",
  "xiaomi12proarchive", "galaxys10plusarchive", "galaxys20ultraarchive",
  "galaxynote10plusarchive", "galaxynote20ultraarchive", "huaweip30proarchive",
  "huaweimate40proarchive", "honor20proarchive", "honor30proarchive",
  "honormagic4proarchive", "nokia9pureviewarchive", "motorolaedge30fusionarchive",
  "motorolarazr5garchive", "sonyxperia5iiarchive", "sonyxperia1iiiarchive",
  "lgv50archive", "nokia8siroccoarchive"
]);

function requireUid(request: { auth?: { uid: string } }): string {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Войди в аккаунт.");
  return uid;
}

function requireString(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim().length === 0) {
    throw new HttpsError("invalid-argument", `Некорректное поле: ${field}.`);
  }
  return value.trim();
}

function phoneCounts(value: unknown, field: string): PhoneCounts {
  if (value === undefined || value === null) return {};
  if (typeof value !== "object" || Array.isArray(value)) {
    throw new HttpsError("invalid-argument", `Некорректный список телефонов: ${field}.`);
  }
  const entries = Object.entries(value);
  if (entries.length > 10) throw new HttpsError("invalid-argument", "В одном предложении можно передать не более 10 моделей.");
  const result: PhoneCounts = {};
  for (const [id, amount] of entries) {
    if (!/^[A-Za-z0-9]+$/.test(id) || !Number.isSafeInteger(amount) || (amount as number) < 1 || (amount as number) > 10) {
      throw new HttpsError("invalid-argument", "Некорректное количество телефонов.");
    }
    if (upgradeOnlyPhoneIds.has(id)) {
      throw new HttpsError("failed-precondition", "Эти редкие телефоны нельзя передавать через обмен.");
    }
    result[id] = amount as number;
  }
  return result;
}

function gameData(user: DocumentData): DocumentData {
  return user.game && typeof user.game === "object" ? user.game as DocumentData : {};
}

function inventoryData(game: DocumentData): PhoneCounts {
  const value = game.inventory;
  if (!value || typeof value !== "object" || Array.isArray(value)) return {};
  const result: PhoneCounts = {};
  for (const [id, amount] of Object.entries(value)) {
    if (Number.isSafeInteger(amount) && (amount as number) > 0) result[id] = amount as number;
  }
  return result;
}

function assertHasPhones(inventory: PhoneCounts, requested: PhoneCounts): void {
  for (const [id, amount] of Object.entries(requested)) {
    if ((inventory[id] ?? 0) < amount) {
      throw new HttpsError("failed-precondition", "В коллекции больше нет выбранного телефона.");
    }
  }
}

function transferPhones(
  inventory: PhoneCounts,
  removed: PhoneCounts,
  added: PhoneCounts
): PhoneCounts {
  const result = { ...inventory };
  for (const [id, amount] of Object.entries(removed)) {
    const remaining = (result[id] ?? 0) - amount;
    if (remaining > 0) result[id] = remaining;
    else delete result[id];
  }
  for (const [id, amount] of Object.entries(added)) result[id] = (result[id] ?? 0) + amount;
  return result;
}

function addDiscovered(game: DocumentData, phoneIds: string[]): string[] {
  const found = new Set(Array.isArray(game.discoveredPhones) ? game.discoveredPhones.filter((id): id is string => typeof id === "string") : []);
  phoneIds.forEach((id) => found.add(id));
  return [...found];
}

async function assertFriends(transaction: Transaction, firstUid: string, secondUid: string): Promise<void> {
  const firstRef = db.doc(`users/${firstUid}/friends/${secondUid}`);
  const secondRef = db.doc(`users/${secondUid}/friends/${firstUid}`);
  const [first, second] = await Promise.all([transaction.get(firstRef), transaction.get(secondRef)]);
  if (!first.exists || !second.exists) throw new HttpsError("permission-denied", "Обмен доступен только между друзьями.");
}

export const sendFriendRequest = onCall({ region }, async (request) => {
  const uid = requireUid(request);
  const email = requireString(request.data?.email, "email").toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) throw new HttpsError("invalid-argument", "Укажи корректный email.");

  const matches = await db.collectionGroup("private").where("emailLowercase", "==", email).limit(1).get();
  const targetPrivate = matches.docs[0];
  const targetUid = targetPrivate?.get("uid");
  if (typeof targetUid !== "string") throw new HttpsError("not-found", "Аккаунт с таким email не найден.");
  if (targetUid === uid) throw new HttpsError("failed-precondition", "Нельзя добавить самого себя.");

  const targetFriend = db.doc(`users/${targetUid}/friends/${uid}`);
  const ownFriend = db.doc(`users/${uid}/friends/${targetUid}`);
  const requestRef = db.doc(`users/${targetUid}/friendRequests/${uid}`);
  const [targetFriendDoc, ownFriendDoc, requestDoc, senderDoc] = await Promise.all([
    targetFriend.get(), ownFriend.get(), requestRef.get(), db.doc(`users/${uid}`).get()
  ]);
  if (targetFriendDoc.exists || ownFriendDoc.exists) throw new HttpsError("already-exists", "Вы уже друзья.");
  if (requestDoc.exists) throw new HttpsError("already-exists", "Запрос уже отправлен.");
  await requestRef.set({
    fromUid: uid,
    displayName: senderDoc.get("displayName") ?? "Игрок",
    createdAt: FieldValue.serverTimestamp()
  });
  return { ok: true };
});

export const respondToFriendRequest = onCall({ region }, async (request) => {
  const uid = requireUid(request);
  const fromUid = requireString(request.data?.fromUid, "fromUid");
  const accept = request.data?.accept;
  if (typeof accept !== "boolean" || fromUid === uid) throw new HttpsError("invalid-argument", "Некорректный ответ на запрос.");

  const requestRef = db.doc(`users/${uid}/friendRequests/${fromUid}`);
  await db.runTransaction(async (transaction) => {
    const [requestDoc, ownDoc, senderDoc] = await Promise.all([
      transaction.get(requestRef),
      transaction.get(db.doc(`users/${uid}`)),
      transaction.get(db.doc(`users/${fromUid}`))
    ]);
    if (!requestDoc.exists || !senderDoc.exists || !ownDoc.exists) {
      throw new HttpsError("not-found", "Запрос или профиль уже недоступен.");
    }
    if (accept) {
      const own = ownDoc.data() ?? {};
      const sender = senderDoc.data() ?? {};
      transaction.set(db.doc(`users/${uid}/friends/${fromUid}`), {
        displayName: sender.displayName ?? "Игрок",
        avatarPhoneId: sender.avatarPhoneId ?? "",
        createdAt: FieldValue.serverTimestamp()
      });
      transaction.set(db.doc(`users/${fromUid}/friends/${uid}`), {
        displayName: own.displayName ?? "Игрок",
        avatarPhoneId: own.avatarPhoneId ?? "",
        createdAt: FieldValue.serverTimestamp()
      });
    }
    transaction.delete(requestRef);
  });
  return { ok: true };
});

export const updatePublicProfile = onCall({ region }, async (request) => {
  const uid = requireUid(request);
  const displayName = requireString(request.data?.displayName, "displayName");
  const avatarPhoneId = request.data?.avatarPhoneId;
  if (displayName.length < 2 || displayName.length > 24) {
    throw new HttpsError("invalid-argument", "Имя должно содержать от 2 до 24 символов.");
  }
  if (typeof avatarPhoneId !== "string" || (avatarPhoneId && !/^[A-Za-z0-9]+$/.test(avatarPhoneId))) {
    throw new HttpsError("invalid-argument", "Некорректный аватар.");
  }

  const userRef = db.doc(`users/${uid}`);
  const friends = await userRef.collection("friends").get();
  if (friends.size > 450) throw new HttpsError("resource-exhausted", "Слишком много друзей для обновления профиля.");
  const batch = db.batch();
  batch.update(userRef, { displayName, avatarPhoneId });
  for (const friend of friends.docs) {
    batch.set(
      db.doc(`users/${friend.id}/friends/${uid}`),
      { displayName, avatarPhoneId },
      { merge: true }
    );
  }
  await batch.commit();
  return { ok: true };
});

export const ensurePrivateAccount = onCall({ region }, async (request) => {
  const uid = requireUid(request);
  const email = request.auth?.token.email;
  if (typeof email !== "string" || !email.trim()) {
    throw new HttpsError("failed-precondition", "У аккаунта не указан email.");
  }
  await db.doc(`users/${uid}/private/account`).set({
    emailLowercase: email.trim().toLowerCase(),
    uid
  });
  return { ok: true };
});

export const createTradeOffer = onCall({ region }, async (request) => {
  const uid = requireUid(request);
  const friendUid = requireString(request.data?.friendUid, "friendUid");
  if (uid === friendUid) throw new HttpsError("invalid-argument", "Нельзя обмениваться с самим собой.");
  const offeredPhones = phoneCounts(request.data?.offeredPhones, "offeredPhones");
  const requestedPhones = phoneCounts(request.data?.requestedPhones, "requestedPhones");
  const requestedCoins = request.data?.requestedCoins ?? 0;
  if (Object.keys(offeredPhones).length === 0) throw new HttpsError("invalid-argument", "В предложении должен быть телефон.");
  if (typeof requestedCoins !== "number" || !Number.isSafeInteger(requestedCoins) || requestedCoins < 0 || requestedCoins > 1_000_000) {
    throw new HttpsError("invalid-argument", "Некорректная цена в монетах.");
  }

  const senderRef = db.doc(`users/${uid}`);
  const recipientRef = db.doc(`users/${friendUid}`);
  const tradeRef = db.collection("trades").doc();
  await db.runTransaction(async (transaction) => {
    await assertFriends(transaction, uid, friendUid);
    const [senderDoc, recipientDoc] = await Promise.all([
      transaction.get(senderRef), transaction.get(recipientRef)
    ]);
    if (!senderDoc.exists || !recipientDoc.exists) throw new HttpsError("not-found", "Профиль друга не найден.");
    const senderGame = gameData(senderDoc.data() ?? {});
    assertHasPhones(inventoryData(senderGame), offeredPhones);
    transaction.create(tradeRef, {
      fromUid: uid,
      toUid: friendUid,
      fromName: senderDoc.get("displayName") ?? "Игрок",
      offeredPhones,
      requestedPhones,
      requestedCoins,
      status: "open",
      createdAt: FieldValue.serverTimestamp()
    });
  });
  return { ok: true };
});

export const acceptTrade = onCall({ region }, async (request) => {
  const uid = requireUid(request);
  const tradeId = requireString(request.data?.tradeId, "tradeId");
  const tradeRef = db.doc(`trades/${tradeId}`);

  await db.runTransaction(async (transaction) => {
    const tradeDoc = await transaction.get(tradeRef);
    if (!tradeDoc.exists || tradeDoc.get("status") !== "open") {
      throw new HttpsError("failed-precondition", "Предложение уже закрыто.");
    }
    const fromUid = tradeDoc.get("fromUid");
    const toUid = tradeDoc.get("toUid");
    if (toUid !== uid || typeof fromUid !== "string") {
      throw new HttpsError("permission-denied", "Это предложение адресовано другому игроку.");
    }
    await assertFriends(transaction, fromUid, toUid);
    const fromRef = db.doc(`users/${fromUid}`);
    const toRef = db.doc(`users/${toUid}`);
    const [fromDoc, toDoc] = await Promise.all([transaction.get(fromRef), transaction.get(toRef)]);
    if (!fromDoc.exists || !toDoc.exists) throw new HttpsError("not-found", "Профиль участника не найден.");

    const offeredPhones = phoneCounts(tradeDoc.get("offeredPhones"), "offeredPhones");
    const requestedPhones = phoneCounts(tradeDoc.get("requestedPhones"), "requestedPhones");
    const requestedCoinsValue = tradeDoc.get("requestedCoins");
    if (typeof requestedCoinsValue !== "number" || !Number.isSafeInteger(requestedCoinsValue) || requestedCoinsValue < 0) {
      throw new HttpsError("failed-precondition", "У предложения повреждены данные цены.");
    }
    const requestedCoins = requestedCoinsValue;

    const fromGame = gameData(fromDoc.data() ?? {});
    const toGame = gameData(toDoc.data() ?? {});
    const fromInventory = inventoryData(fromGame);
    const toInventory = inventoryData(toGame);
    assertHasPhones(fromInventory, offeredPhones);
    assertHasPhones(toInventory, requestedPhones);
    const toBalance = Number.isSafeInteger(toGame.balance) ? toGame.balance as number : 0;
    if (toBalance < requestedCoins) throw new HttpsError("failed-precondition", "У друга не хватает монет.");

    const nextFromInventory = transferPhones(fromInventory, offeredPhones, requestedPhones);
    const nextToInventory = transferPhones(toInventory, requestedPhones, offeredPhones);
    const fromBalance = Number.isSafeInteger(fromGame.balance) ? fromGame.balance as number : 0;
    const offeredIds = Object.keys(offeredPhones);
    const requestedIds = Object.keys(requestedPhones);
    transaction.update(fromRef, {
      game: {
        ...fromGame,
        inventory: nextFromInventory,
        balance: fromBalance + requestedCoins,
        discoveredPhones: addDiscovered(fromGame, requestedIds)
      }
    });
    transaction.update(toRef, {
      game: {
        ...toGame,
        inventory: nextToInventory,
        balance: toBalance - requestedCoins,
        discoveredPhones: addDiscovered(toGame, offeredIds)
      }
    });
    transaction.update(tradeRef, {
      status: "accepted",
      acceptedAt: FieldValue.serverTimestamp()
    });
  });
  return { ok: true };
});

export const closeTrade = onCall({ region }, async (request) => {
  const uid = requireUid(request);
  const tradeId = requireString(request.data?.tradeId, "tradeId");
  const tradeRef = db.doc(`trades/${tradeId}`);
  await db.runTransaction(async (transaction) => {
    const trade = await transaction.get(tradeRef);
    if (!trade.exists || trade.get("status") !== "open") {
      throw new HttpsError("failed-precondition", "Предложение уже закрыто.");
    }
    if (trade.get("fromUid") !== uid && trade.get("toUid") !== uid) {
      throw new HttpsError("permission-denied", "Нельзя закрыть чужое предложение.");
    }
    transaction.update(tradeRef, {
      status: "closed",
      closedAt: FieldValue.serverTimestamp(),
      closedBy: uid
    });
  });
  return { ok: true };
});

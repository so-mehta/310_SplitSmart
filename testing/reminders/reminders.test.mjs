import { after, before, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { collection, deleteDoc, doc, getCountFromServer, getDocFromServer, getDocsFromServer,
  query, setDoc, updateDoc, where } from 'firebase/firestore';
let env;
const original = { groupId: 'roommates', groupName: 'Roommates', senderId: 'alice', senderName: 'Alice',
  recipientId: 'bob', amountCents: 1251, createdAt: 123456789, read: false };
const client = uid => env.authenticatedContext(uid).firestore();
const ref = db => doc(db, 'reminders', 'payment');
const inbox = (db, uid) => query(collection(db, 'reminders'), where('recipientId', '==', uid));
before(async () => {
  assert.ok(process.env.FIRESTORE_EMULATOR_HOST, 'Run npm test to start the local emulator');
  env = await initializeTestEnvironment({ projectId: 'demo-splitsmart-reminders',
    firestore: { rules: readFileSync(new URL('../../firestore.rules', import.meta.url), 'utf8') } });
});
after(async () => { if (env) await env.cleanup(); });
beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async ctx => {
    await setDoc(doc(ctx.firestore(), 'groups', 'roommates'), {
      ownerId: 'alice', memberIds: ['alice', 'bob', 'carol'], name: 'Roommates' });
  });
  await assertSucceeds(setDoc(ref(client('alice')), original));
});
test('a fresh recipient client reloads every field from the server', async () => {
  assert.deepEqual((await assertSucceeds(getDocFromServer(ref(client('bob'))))).data(), original);
  const reopened = await assertSucceeds(getDocsFromServer(inbox(client('bob'), 'bob')));
  assert.equal(reopened.size, 1);
  assert.equal(reopened.docs[0].id, 'payment');
  assert.deepEqual(reopened.docs[0].data(), original);
});
test('read and unread updates survive fresh clients without changing the snapshot', async () => {
  await assertSucceeds(updateDoc(ref(client('bob')), { read: true }));
  assert.deepEqual((await getDocFromServer(ref(client('bob')))).data(), { ...original, read: true });
  let unread = query(inbox(client('bob'), 'bob'), where('read', '==', false));
  assert.equal((await assertSucceeds(getCountFromServer(unread))).data().count, 0);
  await assertSucceeds(updateDoc(ref(client('bob')), { read: false }));
  assert.deepEqual((await getDocFromServer(ref(client('bob')))).data(), original);
  unread = query(inbox(client('bob'), 'bob'), where('read', '==', false));
  assert.equal((await assertSucceeds(getCountFromServer(unread))).data().count, 1);
});
test('sender, other members, strangers and signed-out users cannot read or update it', async () => {
  for (const db of [client('alice'), client('carol'), client('outsider'), env.unauthenticatedContext().firestore()]) {
    await assertFails(getDocFromServer(ref(db)));
    await assertFails(getDocsFromServer(inbox(db, 'bob')));
    await assertFails(updateDoc(ref(db), { read: true }));
  }
});
test('inbox queries isolate recipients and reject an unfiltered collection read', async () => {
  await assertSucceeds(setDoc(doc(client('alice'), 'reminders', 'for-carol'), { ...original, recipientId: 'carol' }));
  const mine = await assertSucceeds(getDocsFromServer(inbox(client('bob'), 'bob')));
  assert.deepEqual(mine.docs.map(d => d.id), ['payment']);
  await assertFails(getDocsFromServer(collection(client('bob'), 'reminders')));
  assert.equal((await getDocsFromServer(inbox(client('carol'), 'carol'))).size, 1);
});
test('recipient cannot alter details or write a non-boolean read flag', async () => {
  for (const change of [{ amountCents: 1 }, { groupId: 'another' }, { groupName: 'Changed' },
    { senderId: 'carol' }, { senderName: 'Carol' }, { recipientId: 'carol' },
    { createdAt: 0 }, { read: 'true' }, { extra: 'unexpected' }]) {
    await assertFails(updateDoc(ref(client('bob')), change));
  }
  assert.deepEqual((await getDocFromServer(ref(client('bob')))).data(), original);
});
test('updating a missing reminder fails rather than creating a partial record', async () => {
  const missing = doc(client('bob'), 'reminders', 'missing');
  await assertFails(updateDoc(missing, { read: true }));
  assert.equal((await assertSucceeds(getDocFromServer(missing))).exists(), false);
});
test('snapshots remain readable after the associated group is deleted', async () => {
  await env.withSecurityRulesDisabled(ctx => deleteDoc(doc(ctx.firestore(), 'groups', 'roommates')));
  assert.deepEqual((await assertSucceeds(getDocFromServer(ref(client('bob'))))).data(), original);
  await assertSucceeds(updateDoc(ref(client('bob')), { read: true }));
});
test('reminders cannot be deleted or overwritten by their sender', async () => {
  await assertFails(deleteDoc(ref(client('bob'))));
  await assertFails(deleteDoc(ref(client('alice'))));
  await assertFails(setDoc(ref(client('alice')), { ...original, amountCents: 2500 }));
  assert.deepEqual((await getDocFromServer(ref(client('bob')))).data(), original);
});

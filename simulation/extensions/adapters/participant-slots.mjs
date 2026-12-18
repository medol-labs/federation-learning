import {readFileSync} from 'node:fs';
import {participantPackage} from '../../../operations/extensions/secure-aggregation/packages.mjs';
import {instanceSlot, instanceOverlay, createKubernetesInstances} from '../../src/runtime/kubernetes-instances.mjs';

const bundle = JSON.parse(readFileSync(new URL('../../../operations/extensions/participant-package.json', import.meta.url), 'utf8'));

export const participantSlot = (namespace, slot, access) => instanceSlot(bundle, namespace, slot, access);
export const participantOverlay = options => instanceOverlay(participantPackage(bundle, options), options);
export const createParticipantSlots = options => createKubernetesInstances(participantPackage(bundle, options), options);

/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import postAuthorizationToken from '../utils/postAuthorizationToken';

import type {Command, Editor} from '@ckeditor/ckeditor5-core';
import type {ContextualBalloon, View} from '@ckeditor/ckeditor5-ui';

import type {AIAssistantOpenCommand} from '../AIAssistantChat/AIAssistant';

export type TriggerProps = Omit<
	AIAssistantOpenCommand,
	'anchorId' | 'triggerId'
> & {
	anchorId?: string;
	className?: string;
	hideLabel?: boolean;
	label?: string;
	triggerId?: string;
};

export type RemoteTrigger = {
	unmount(): void;
	update(props: TriggerProps): void;
};

export type RemoteAIAssistant = {
	close(): void;
	getState(): {command: AIAssistantOpenCommand | null};
	initWritingAssistant(
		editor: Editor,
		ckeditor: {
			Command: typeof Command;
			ContextualBalloon: typeof ContextualBalloon;
			View: typeof View;
		}
	): void;
	open(command: AIAssistantOpenCommand): void;
	renderTrigger(container: Element, props: TriggerProps): RemoteTrigger;
};

const PATH = '/o/liferay-aihub-assistant';

const TIMEOUT = 10000;

let promise: Promise<RemoteAIAssistant | null> | null = null;

function loadStylesheet(url: string) {
	if (document.querySelector(`link[href="${url}"]`)) {
		return;
	}

	const link = document.createElement('link');

	link.href = url;
	link.rel = 'stylesheet';

	document.head.appendChild(link);
}

async function load(): Promise<RemoteAIAssistant | null> {
	const token = await postAuthorizationToken();

	if (!token) {
		promise = null;

		return null;
	}

	const url = `${token.serviceURL}${PATH}`;

	try {
		loadStylesheet(`${url}/index.css`);

		const timeout = new Promise<never>((_, reject) =>
			setTimeout(
				() => reject(new Error(`Timed out loading ${url}`)),
				TIMEOUT
			)
		);

		const assistant = await Promise.race([
			import(/* webpackIgnore: true */ `${url}/index.js`),
			timeout,
		]);

		return assistant as RemoteAIAssistant;
	}
	catch (error) {
		console.warn((error as Error).message);

		promise = null;

		return null;
	}
}

export default function loadAIAssistant() {
	promise ??= load();

	return promise;
}

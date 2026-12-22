/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Command, Plugin} from '@ckeditor/ckeditor5-core';
import {ContextualBalloon, View} from '@ckeditor/ckeditor5-ui';

import loadAIAssistant from './loadAIAssistant';

export default class RemoteWritingAssistant extends Plugin {
	static get requires() {
		return [ContextualBalloon];
	}

	init() {
		this._load();
	}

	async _load() {
		const assistant = await loadAIAssistant();

		if (!assistant || this.editor.state === 'destroyed') {
			return;
		}

		assistant.initWritingAssistant(this.editor, {
			Command,
			ContextualBalloon,
			View,
		});
	}
}

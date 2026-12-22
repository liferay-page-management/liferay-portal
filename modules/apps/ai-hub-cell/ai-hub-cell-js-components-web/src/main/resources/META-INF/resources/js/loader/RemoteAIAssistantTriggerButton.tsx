/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React, {useEffect, useRef} from 'react';

import loadAIAssistant, {RemoteTrigger, TriggerProps} from './loadAIAssistant';

const RemoteAIAssistantTriggerButton: React.FC<TriggerProps> = (props) => {
	const containerRef = useRef<HTMLSpanElement>(null);
	const propsRef = useRef(props);
	const triggerRef = useRef<RemoteTrigger | null>(null);

	useEffect(() => {
		propsRef.current = props;

		triggerRef.current?.update(props);
	});

	useEffect(() => {
		let mounted = true;

		(async () => {
			const assistant = await loadAIAssistant();

			if (!assistant || !mounted || !containerRef.current) {
				return;
			}

			triggerRef.current = assistant.renderTrigger(
				containerRef.current,
				propsRef.current
			);
		})();

		return () => {
			mounted = false;

			triggerRef.current?.unmount();
			triggerRef.current = null;
		};
	}, []);

	return <span className="d-inline-flex" ref={containerRef} />;
};

export default RemoteAIAssistantTriggerButton;
